import request from './request'

// 某件闲置的评价列表
export function listProductReviews(productId) {
  return request.get(`/products/${productId}/reviews`)
}

// 某个卖家收到的全部评价（跨闲置，闲置下架后仍可见）
export function listSellerReviews(sellerId, params) {
  return request.get(`/sellers/${sellerId}/reviews`, { params })
}

// 买家提交评价
export function createReview(data) {
  return request.post('/reviews', data)
}

// 当前买家是否购买过某闲置（买了才能评价）。详情页次要请求：失败静默
export function checkPurchased(productId) {
  return request.get(`/products/${productId}/purchased`, { silent: true })
}

// 管理端评价列表
export function listManageReviews(params) {
  return request.get('/admin/reviews', { params })
}

// 我发出的评价（学生作为买家，可回看卖家是否已回复）
export function listMyReviews(params) {
  return request.get('/admin/reviews/mine', { params })
}

// 回复评价
export function replyReview(reviewId, reply) {
  return request.post(`/admin/reviews/${reviewId}/reply`, { reply })
}

// 删除回复（保留评论本身）
export function deleteReviewReply(reviewId) {
  return request.delete(`/admin/reviews/${reviewId}/reply`)
}

// 删除评论
export function deleteReview(reviewId) {
  return request.delete(`/admin/reviews/${reviewId}`)
}
