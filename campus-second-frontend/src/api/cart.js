import request from './request'

// 获取购物车
export function getCart() {
  return request.get('/cart')
}

// 加入购物车
export function addToCart(data) {
  return request.post('/cart', data)
}

// 删除购物车项
export function removeCartItem(id) {
  return request.delete(`/cart/${id}`)
}
