import request from './request'

// 今日概览
export function getDashboardOverview() {
  return request.get('/admin/dashboard/overview')
}

// 商品销量排行
export function getTopProducts(params) {
  return request.get('/admin/dashboard/top-products', { params })
}

// 近N日趋势
export function getTrend(params) {
  return request.get('/admin/dashboard/trend', { params })
}
