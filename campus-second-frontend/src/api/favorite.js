import request from './request'

// 我的收藏列表（带商品信息）
export function getFavorites() {
  return request.get('/favorites')
}

// 我收藏过的商品 id，商品列表用来点亮图标
export function getFavoriteIds() {
  return request.get('/favorites/ids')
}

// 单个商品是否已收藏。详情页的次要请求：失败静默，别弹框打断浏览
export function getFavoriteStatus(productId) {
  return request.get(`/favorites/${productId}/status`, { silent: true })
}

// 收藏 / 取消收藏，返回操作后的状态
export function toggleFavorite(productId) {
  return request.post(`/favorites/${productId}`)
}
