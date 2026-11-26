import request from './request'

// 上传并更新头像（formData 带 file 字段）
export function uploadAvatar(formData) {
  return request.post('/users/me/avatar', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// 修改个人资料（用户名、手机号）
export function updateProfile(data) {
  return request.put('/users/me', data)
}

// 修改密码，要传原密码
export function updatePassword(data) {
  return request.put('/users/me/password', data)
}
