import request from './request'

// 注册。学生账号注册后即可登录，不需要审核
export function register(data) {
  return request.post('/auth/register', data)
}

// 登录
export function login(data) {
  return request.post('/auth/login', data)
}
