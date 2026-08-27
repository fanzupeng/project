/**
 * 时间格式化工具（统一，供聊天/报告/历史记录复用）
 */

/** 时间戳（ms）或 "yyyy-MM-dd HH:mm:ss" → "HH:mm" */
export function formatTime(ts) {
  if (!ts && ts !== 0) return ''
  const d = typeof ts === 'number' ? new Date(ts) : new Date(String(ts).replace('T', ' '))
  if (Number.isNaN(d.getTime())) return ''
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/** 时间戳或 "yyyy-MM-dd HH:mm:ss" → "yyyy-MM-dd HH:mm:ss"（截断到 19 位） */
export function formatDateTime(t) {
  if (!t) return ''
  return String(t).replace('T', ' ').slice(0, 19)
}
