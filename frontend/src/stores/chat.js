import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { createWsClient } from '@/utils/ws'
import { createSession as apiCreateSession, getConsultationList, finishSession } from '@/api/consultation'
import { getChatHistory } from '@/api/chat'
import { formatTime } from '@/utils/format'

/**
 * 问诊会话状态机：会话列表 / 当前会话消息 / WebSocket 生命周期
 *
 * WS 策略：维护**单一活跃连接**（非响应式闭包变量 client），切换会话 = 断旧连新。
 * 后端握手绑定 sessionId，一个连接只服务一个会话，故不做每会话连接池。
 * 切换竞态：先 disconnect 再 connect，handleFrame 再按 frame.sessionId 兜底过滤旧帧。
 */
export const useChatStore = defineStore('chat', () => {
  const sessionList = ref([]) // /consultation/list 返回的全部会话
  const activeSessionId = ref(null) // Number
  const activeSessionStatus = ref(null) // 1进行中 2已结束 3已取消
  const messages = ref([]) // { id, role, content, time, streaming }
  const wsConnected = ref(false)
  const sending = ref(false) // 流式回复中，锁输入
  const loadingSessions = ref(false)
  const loadingMessages = ref(false)
  const wsError = ref('')
  const autoSendText = ref('') // 症状快捷入口待自动发送的首条消息

  let client = null // 唯一活跃 WS（非响应式）

  /** 最近一个"进行中"会话 id（供 /chat 无 query 时复用，避免反复建空会话） */
  const latestActiveId = computed(() => {
    const s = sessionList.value.find((x) => Number(x.status) === 1)
    return s ? Number(s.id) : null
  })

  function normalizeMsg(m) {
    return {
      id: `${m.msgTime}-${m.role}`,
      role: m.role,
      content: m.content,
      time: formatTime(m.msgTime),
      streaming: false
    }
  }

  // ---------------- WebSocket 生命周期 ----------------

  function connectWs(sessionId) {
    disconnectWs()
    const userStore = useUserStore()
    const url = `${import.meta.env.VITE_WS_URL}?token=${userStore.token}&sessionId=${sessionId}`
    client = createWsClient({
      url,
      onFrame: handleFrame,
      onStatus: (ok, reason) => {
        wsConnected.value = ok
        if (reason) {
          wsError.value = reason
          ElMessage.warning(reason)
        } else {
          wsError.value = ''
        }
      }
    })
    client.connect()
  }

  function disconnectWs() {
    if (client) {
      client.close() // closedByUser=true，不再自动重连
      client = null
    }
    wsConnected.value = false
  }

  // ---------------- 会话操作 ----------------

  async function fetchSessions(force = false) {
    if (!force && sessionList.value.length) return
    loadingSessions.value = true
    try {
      sessionList.value = await getConsultationList()
    } finally {
      loadingSessions.value = false
    }
  }

  async function createSession(symptomDesc = '') {
    const id = await apiCreateSession({ symptomDesc })
    sessionList.value.unshift({
      id,
      sessionCode: '',
      symptomDesc,
      status: 1,
      reportStatus: 0,
      deptName: '',
      riskLevel: '',
      startTime: new Date().toISOString()
    })
    return id
  }

  async function switchSession(id) {
    if (!id) return
    sending.value = false // 丢弃本地未完成的流式内容，防输入锁残留
    disconnectWs() // 断旧连新
    activeSessionId.value = Number(id)
    const s = sessionList.value.find((x) => Number(x.id) === Number(id))
    activeSessionStatus.value = s?.status ?? null
    messages.value = []
    loadingMessages.value = true
    try {
      messages.value = (await getChatHistory(id)).map(normalizeMsg)
    } catch {
      /* 历史加载失败不阻塞 */
    } finally {
      loadingMessages.value = false
    }
    // 仅"进行中"会话连 WS；已结束/已取消只读
    if (activeSessionStatus.value === 1) {
      connectWs(id)
    }
  }

  function setAutoSend(text) {
    autoSendText.value = text
  }

  // ---------------- 消息发送与帧处理 ----------------

  function sendMessage(content) {
    const text = (content || '').trim()
    if (!text || !wsConnected.value || sending.value || !activeSessionId.value) return
    messages.value.push({ role: 'user', content: text, time: formatTime(Date.now()), streaming: false })
    sending.value = true
    client.send({ type: 'user', sessionId: Number(activeSessionId.value), content: text })
  }

  function handleFrame(frame) {
    // 兜底过滤旧会话帧（切换竞态）
    if (frame.sessionId != null && Number(frame.sessionId) !== Number(activeSessionId.value)) return

    switch (frame.type) {
      case 'ready':
        wsConnected.value = true
        if (autoSendText.value) {
          const t = autoSendText.value
          autoSendText.value = ''
          sendMessage(t)
        }
        break
      case 'chunk': {
        sending.value = true
        const last = messages.value[messages.value.length - 1]
        if (last && last.role === 'assistant' && last.streaming) {
          last.content += frame.content
        } else {
          messages.value.push({
            role: 'assistant',
            content: frame.content,
            time: formatTime(frame.timestamp),
            streaming: true
          })
        }
        break
      }
      case 'done': {
        const last = messages.value[messages.value.length - 1]
        if (last && last.role === 'assistant') last.streaming = false
        sending.value = false
        break
      }
      case 'error':
        sending.value = false
        ElMessage.error(frame.content || '服务异常')
        break
      default:
        break
    }
  }

  async function finishActive() {
    if (!activeSessionId.value) return null
    const vo = await finishSession(activeSessionId.value)
    const idx = sessionList.value.findIndex((x) => Number(x.id) === Number(activeSessionId.value))
    if (idx >= 0) {
      Object.assign(sessionList.value[idx], {
        status: vo.status,
        deptName: vo.deptName,
        reportStatus: vo.reportStatus,
        riskLevel: vo.riskLevel
      })
    }
    activeSessionStatus.value = vo.status
    messages.value = (vo.messages || []).map(normalizeMsg)
    disconnectWs()
    sending.value = false
    return vo
  }

  return {
    sessionList,
    activeSessionId,
    activeSessionStatus,
    messages,
    wsConnected,
    sending,
    loadingSessions,
    loadingMessages,
    wsError,
    latestActiveId,
    fetchSessions,
    createSession,
    switchSession,
    setAutoSend,
    sendMessage,
    finishActive,
    connectWs,
    disconnectWs
  }
})
