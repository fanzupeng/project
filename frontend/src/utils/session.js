/**
 * 会话 / 报告状态展示工具（文案 + el-tag 类型映射）
 * 状态：status 1进行中 2已结束 3已取消；reportStatus 0未生成 1生成中 2完成 3失败
 */

/** 会话状态文案（优先报告状态，其次会话状态） */
export function sessionStatusText(row) {
  if (row.reportStatus === 1) return '报告生成中'
  if (row.reportStatus === 2) return '已完成'
  if (row.reportStatus === 3) return '生成失败'
  if (row.status === 1) return '进行中'
  if (row.status === 2) return '已结束'
  if (row.status === 3) return '已取消'
  return '未知'
}

/** 对应 el-tag type */
export function sessionStatusType(row) {
  if (row.reportStatus === 1) return 'warning'
  if (row.reportStatus === 2) return 'success'
  if (row.reportStatus === 3) return 'danger'
  if (row.status === 1) return 'primary'
  if (row.status === 2) return 'info'
  return 'danger'
}

/** 风险等级 → el-tag type */
export function riskType(level) {
  return { 低: 'success', 中: 'warning', 高: 'danger' }[level] || 'info'
}
