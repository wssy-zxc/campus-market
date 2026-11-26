import request from './request'

// 提交订单
export function createOrder(data) {
  return request.post('/orders', data)
}

// 我的订单列表
export function getOrders(params) {
  return request.get('/orders', { params })
}

// 订单详情
export function getOrderDetail(id) {
  return request.get(`/orders/${id}`)
}

// 取消订单
export function cancelOrder(id) {
  return request.patch(`/orders/${id}/cancel`)
}

// 支付订单，payMethod：alipay / wechat / card
export function payOrder(id, payMethod) {
  return request.post(`/orders/${id}/pay`, { payMethod })
}

// 申请退款（refundType：1-仅退款，2-退货退款）
export function applyRefund(id, data) {
  return request.put(`/orders/${id}/refund`, data)
}

// 和对方谈不拢时申请平台介入，reason 是买家的诉求说明
export function requestOrderDispute(id, reason) {
  return request.put(`/orders/${id}/dispute`, { reason })
}

// 确认收货
export function confirmReceive(id) {
  return request.patch(`/orders/${id}/receive`)
}

// 删除订单
export function deleteOrder(id) {
  return request.delete(`/orders/${id}`)
}
