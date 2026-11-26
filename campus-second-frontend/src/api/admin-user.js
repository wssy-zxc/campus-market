import request from './request'

// 用户列表。params: keyword / role / page / size
export function listUsers(params) {
  return request.get('/admin/users', { params })
}

// 分类统计（各角色人数）。params: keyword
export function getUserStats(params) {
  return request.get('/admin/users/stats', { params })
}

// 启用/禁用账号。status: 1 正常 / 0 禁用
export function setUserStatus(id, status) {
  return request.put(`/admin/users/${id}/status`, { status })
}

// 用户详情：账号信息 + 订单数 + 累计消费
export function getUserDetail(id) {
  return request.get(`/admin/users/${id}`)
}

// 重置密码为平台默认密码，返回新密码（明文，转告用户用）
export function resetUserPassword(id) {
  return request.put(`/admin/users/${id}/password`)
}
