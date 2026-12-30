export const eventStatuses: Record<string, string> = {
  PENDING_TRIGGER: '待触发',
  TRIGGERED: '已触发',
  NOTIFIED: '已创建通知',
  UNREACHABLE: '无法联系',
  SAFE_CONFIRMED: '已确认安全',
  CLOSED: '已关闭',
}

export const labels: Record<string, string> = {
  ...eventStatuses,
  BOUND: '已绑定',
  UNBOUND: '已解绑',
  EXPIRED: '已过期',
  SENT: '已模拟发送',
  FAILED: '发送失败',
  CANCELLED: '已取消',
}
