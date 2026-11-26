import request from './request'

// ---- 轮播图 ----

export function listBanners() {
  return request.get('/admin/system/banners')
}

export function createBanner(data) {
  return request.post('/admin/system/banners', data)
}

export function updateBanner(id, data) {
  return request.put(`/admin/system/banners/${id}`, data)
}

export function deleteBanner(id) {
  return request.delete(`/admin/system/banners/${id}`)
}

// ---- 平台公告 ----

export function listAnnouncements() {
  return request.get('/admin/system/announcements')
}

export function createAnnouncement(data) {
  return request.post('/admin/system/announcements', data)
}

export function updateAnnouncement(id, data) {
  return request.put(`/admin/system/announcements/${id}`, data)
}

export function deleteAnnouncement(id) {
  return request.delete(`/admin/system/announcements/${id}`)
}

// ---- 平台基础参数 ----

export function listSettings() {
  return request.get('/admin/system/settings')
}

// 批量保存，参数就是 { 参数名: 参数值 }
export function saveSettings(data) {
  return request.put('/admin/system/settings', data)
}

// ---- 站内消息推送 ----

// 发系统消息。不传 userId 就是全员学生。
export function broadcastNotification(data) {
  return request.post('/admin/system/notifications', data)
}
