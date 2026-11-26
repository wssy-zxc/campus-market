import request from './request'

// 后台订单列表
export function getAdminOrders(params) {
  return request.get('/admin/orders', { params })
}

// 后台订单详情
export function getAdminOrderDetail(id) {
  return request.get(`/admin/orders/${id}`)
}

// 后台删除订单
export function adminDeleteOrder(id) {
  return request.delete(`/admin/orders/${id}`)
}

// 确认交付（卖家当面把闲置交给买家）
export function shipOrder(id, data) {
  return request.post(`/admin/orders/${id}/ship`, data)
}

// 卖家同意买家的取消申请（作废订单、退款并重新上架闲置）
export function agreeCancelOrder(id) {
  return request.post(`/admin/orders/${id}/agree-cancel`)
}

// 平台强制关闭违规订单（仅管理员，需写明原因）
export function forceCloseOrder(id, data) {
  return request.post(`/admin/orders/${id}/force-close`, data)
}

// 平台介入纠纷。disputeStatus: 1 介入中 / 2 已处理（已处理要写 note）
export function setOrderDispute(id, data) {
  return request.put(`/admin/orders/${id}/dispute`, data)
}

// 处理买家退款申请。refundStatus: 4 同意退款 / 3 拒绝（拒绝要写 note）
export function handleOrderRefund(id, data) {
  return request.put(`/admin/orders/${id}/refund`, data)
}

// 放款：买家确认收到后，平台把这笔托管中的钱结算给卖家
export function settleOrder(id, data) {
  return request.put(`/admin/orders/${id}/settle`, data)
}
