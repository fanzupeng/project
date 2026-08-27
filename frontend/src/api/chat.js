import request from '@/utils/request'

// 非流式对话（REST）
export const sendChat = (data) => request.post('/chat/send', data)

// 会话历史（数据库持久化）
export const getChatHistory = (sessionId) =>
  request.get('/chat/history', { params: { sessionId } })
