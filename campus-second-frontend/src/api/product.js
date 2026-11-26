import request from './request'

// 商品列表
export function getProducts(params) {
  return request.get('/products', { params })
}

// 商品详情
export function getProduct(id) {
  return request.get(`/products/${id}`)
}
