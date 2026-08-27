<template>
  <div class="chat-page">
    <div class="chat-layout">
      <!-- 桌面端左栏：会话列表 -->
      <aside class="session-pane">
        <SessionList
          :sessions="chatStore.sessionList"
          :active-id="chatStore.activeSessionId"
          :loading="chatStore.loadingSessions"
          @select="onSelect"
          @new="onNew"
        />
      </aside>

      <!-- 移动端：会话列表抽屉 -->
      <el-drawer v-model="drawerVisible" direction="ltr" size="82%" class="session-drawer" title="会话">
        <SessionList
          :sessions="chatStore.sessionList"
          :active-id="chatStore.activeSessionId"
          :loading="chatStore.loadingSessions"
          @select="(id) => { drawerVisible = false; onSelect(id) }"
          @new="onNew"
        />
      </el-drawer>

      <!-- 右栏：聊天窗口 -->
      <section class="chat-window">
        <div class="chat-header">
          <el-button class="mobile-menu-btn" text @click="drawerVisible = true">
            <el-icon :size="18"><Menu /></el-icon>
          </el-button>
          <div class="header-info">
            <strong class="ellipsis">{{ headerTitle }}</strong>
            <span class="ws-state" :class="wsStateClass">
              <el-icon :size="12"><component :is="wsStateIcon" /></el-icon>
              {{ wsStateText }}
            </span>
          </div>
          <el-button
            v-if="chatStore.activeSessionStatus === 1"
            size="small"
            :loading="finishing"
            @click="onFinish"
          >
            结束会话并推荐科室
          </el-button>
        </div>

        <el-alert
          v-if="finishedDept"
          :title="`建议就诊科室：${finishedDept}`"
          description="以上基于症状字典的智能导诊建议，仅供参考，最终诊断请以线下医生为准。"
          type="success"
          :closable="false"
          show-icon
          class="finish-tip"
        />

        <div ref="listRef" class="msg-list slim-scroll" v-loading="chatStore.loadingMessages">
          <el-empty
            v-if="!chatStore.messages.length && !chatStore.loadingMessages"
            description="您好，我是 AI 问诊助手。请描述您的症状，我会通过追问帮您初步判断就医方向。"
            :image-size="70"
          />
          <MessageBubble
            v-for="(m, i) in chatStore.messages"
            :key="m.id || i"
            :message="m"
          />
        </div>

        <div v-if="chatStore.activeSessionStatus && chatStore.activeSessionStatus !== 1" class="ended-tip">
          会话已结束 · 可前往「问诊记录」查看报告
        </div>

        <ChatInput
          :disabled="!chatStore.wsConnected || chatStore.sending || chatStore.activeSessionStatus !== 1"
          :sending="chatStore.sending"
          @send="chatStore.sendMessage"
        />
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useChatStore } from '@/stores/chat'
import SessionList from '@/components/chat/SessionList.vue'
import MessageBubble from '@/components/chat/MessageBubble.vue'
import ChatInput from '@/components/chat/ChatInput.vue'

const route = useRoute()
const router = useRouter()
const chatStore = useChatStore()

const drawerVisible = ref(false)
const finishing = ref(false)
const finishedDept = ref('')
const listRef = ref()

const headerTitle = computed(() => {
  const s = chatStore.sessionList.find(
    (x) => Number(x.id) === Number(chatStore.activeSessionId)
  )
  return s?.symptomDesc || 'AI 问诊'
})

const wsStateText = computed(() => {
  if (chatStore.activeSessionStatus && chatStore.activeSessionStatus !== 1) return '会话已结束'
  if (chatStore.sending) return 'AI 正在回复…'
  return chatStore.wsConnected ? '已连接 · 实时流式对话' : '连接中…'
})

const wsStateClass = computed(() => {
  if (chatStore.activeSessionStatus && chatStore.activeSessionStatus !== 1) return 'off'
  return chatStore.wsConnected ? 'on' : 'connecting'
})

const wsStateIcon = computed(() => {
  if (chatStore.activeSessionStatus && chatStore.activeSessionStatus !== 1) return 'CircleClose'
  return chatStore.wsConnected ? 'Connection' : 'Loading'
})

onMounted(async () => {
  await chatStore.fetchSessions()
  const q = route.query
  let targetId

  if (q.sessionId) {
    // 从历史记录"继续对话"进入，恢复指定会话
    targetId = Number(q.sessionId)
    if (!chatStore.sessionList.some((s) => Number(s.id) === targetId)) {
      targetId = chatStore.activeSessionId || chatStore.latestActiveId || (await chatStore.createSession())
    }
  } else if (q.symptom) {
    // 首页症状快捷入口：新建会话 + 自动发首条
    targetId = await chatStore.createSession(String(q.symptom))
    chatStore.setAutoSend(String(q.symptom))
    router.replace({ path: '/chat' }) // 清 query，避免刷新重复建会话
  } else {
    // 复用最近进行中会话，避免反复建空会话
    targetId = chatStore.activeSessionId || chatStore.latestActiveId || (await chatStore.createSession())
  }

  if (targetId != null) await chatStore.switchSession(targetId)
})

// 同一组件内 query 变化（如 ?sessionId=5 → 6）
watch(
  () => route.query.sessionId,
  (v) => {
    if (v) chatStore.switchSession(Number(v))
  }
)

// 消息变化自动滚到底部
watch(
  () => [chatStore.messages.length, chatStore.messages[chatStore.messages.length - 1]?.content],
  async () => {
    await nextTick()
    if (listRef.value) listRef.value.scrollTop = listRef.value.scrollHeight
  },
  { deep: true, flush: 'post' }
)

onUnmounted(() => chatStore.disconnectWs())

async function onSelect(id) {
  await chatStore.switchSession(id)
  finishedDept.value = ''
}

async function onNew() {
  const id = await chatStore.createSession()
  await chatStore.switchSession(id)
  finishedDept.value = ''
}

async function onFinish() {
  finishing.value = true
  try {
    const vo = await chatStore.finishActive()
    finishedDept.value = vo?.deptName || ''
  } finally {
    finishing.value = false
  }
}
</script>

<style scoped lang="scss">
.chat-page {
  height: 100%;

  .chat-layout {
    display: flex;
    gap: 16px;
    height: calc(100vh - 100px);
    min-height: 480px;

    .session-pane {
      width: 300px;
      flex-shrink: 0;
      background: #fff;
      border-radius: 8px;
      padding: 14px;
      overflow: hidden;
    }

    .chat-window {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      background: #fff;
      border-radius: 8px;
      padding: 14px 18px;

      .chat-header {
        display: flex;
        align-items: center;
        gap: 12px;
        padding-bottom: 12px;
        border-bottom: 1px solid #f0f2f5;

        .mobile-menu-btn {
          display: none;
        }

        .header-info {
          flex: 1;
          min-width: 0;
          display: flex;
          flex-direction: column;
          gap: 2px;

          strong {
            font-size: 15px;
          }

          .ws-state {
            display: inline-flex;
            align-items: center;
            gap: 4px;
            font-size: 12px;
            color: #909399;

            &.on {
              color: #67c23a;
            }
            &.connecting {
              color: #e6a23c;
            }
            &.off {
              color: #909399;
            }
          }
        }
      }

      .finish-tip {
        margin-top: 12px;
      }

      .msg-list {
        flex: 1;
        min-height: 0;
        overflow-y: auto;
        padding: 14px 4px;
      }

      .ended-tip {
        text-align: center;
        color: #909399;
        font-size: 12px;
        padding: 8px 0 2px;
      }
    }
  }
}

@media (max-width: 767.98px) {
  .chat-page {
    .chat-layout {
      height: calc(100vh - 84px);

      .session-pane {
        display: none;
      }

      .chat-window {
        .chat-header {
          .mobile-menu-btn {
            display: inline-flex;
          }
        }
      }
    }
  }
}
</style>
