import request from './request'

// 前台不需要登录的平台内容：首页轮播图、公告条、站点名与客服方式
// 后端只返回已上线/已发布的部分，草稿和下线的拿不到

export function getBanners() {
  return request.get('/banners')
}

export function getAnnouncements(limit = 10) {
  return request.get('/announcements', { params: { limit } })
}

export function getPublicSettings() {
  return request.get('/settings')
}
