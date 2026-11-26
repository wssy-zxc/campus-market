import request from './request'

// 后台闲置列表。学生只返回自己的闲置，管理员返回全部；含已下架闲置
export function getManageProducts(params) {
  return request.get('/admin/products', { params })
}

// 后台取单个闲置（编辑页用）。学生只能取自己的
export function getManageProduct(id) {
  return request.get(`/admin/products/${id}`)
}

// 新增商品
export function createProduct(data) {
  return request.post('/admin/products', data)
}

// 编辑商品
export function updateProduct(id, data) {
  return request.put(`/admin/products/${id}`, data)
}

// 删除商品
export function deleteProduct(id) {
  return request.delete(`/admin/products/${id}`)
}

// 上架/下架
export function updateProductStatus(id, data) {
  return request.patch(`/admin/products/${id}/status`, data)
}

// 商品审核（仅管理员）。auditStatus: 1 通过 / 2 驳回，驳回要填 remark
export function auditProduct(id, data) {
  return request.put(`/admin/products/${id}/audit`, data)
}

// 上传图片
export function uploadImage(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/admin/upload', formData)
}
