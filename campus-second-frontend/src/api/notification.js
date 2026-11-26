import request from './request'

// 我的站内消息，type 可选（1-订单通知，2-系统消息）
export function getNotifications(params) {
  return request.get('/notifications', { params })
}

// 未读数，顶栏小红点
export function getUnreadCount() {
  return request.get('/notifications/unread-count')
}

export function markNotificationRead(id) {
  return request.put(`/notifications/${id}/read`)
}

export function markAllNotificationsRead() {
  return request.put('/notifications/read-all')
}

export function deleteNotification(id) {
  return request.delete(`/notifications/${id}`)
}
