import request from '@/utils/request'

// 获取当前启用的问诊问卷
export const getQuestionnaire = () => request.get('/questionnaire/current')

// 提交问卷，返回问诊会话 ID
export const submitQuestionnaire = (data) => request.post('/questionnaire/submit', data)

// 创建在线咨询会话，返回会话 ID
export const createSession = (data) => request.post('/consultation/session', data)

// 我的问诊会话列表
export const getConsultationList = () => request.get('/consultation/list')

// 问诊会话 / 报告详情
export const getConsultation = (id) => request.get(`/consultation/${id}`)

// 重新生成报告
export const regenerateReport = (id) => request.post(`/consultation/${id}/regenerate`)

// 结束在线咨询会话（推荐科室并归档）
export const finishSession = (id) => request.post(`/consultation/${id}/finish`)
