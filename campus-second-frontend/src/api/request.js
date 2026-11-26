import axios from 'axios'
import { getToken } from '@/utils/auth'
import { ElMessage } from 'element-plus'
import router from '@/router'

const request = axios.create({
  // 正常从 .env 读 /api/v1；env 文件缺失时兜底，避免所有请求丢前缀全挂
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: 10000
})

request.interceptors.request.use(config => {
  const token = getToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

/**
 * 退出登录的统一入口。
 *
 * 这里用动态 import 而不是顶部静态 import，是为了打断
 * request → store → api → request 的循环依赖：模块初始化阶段 store 还没建好。
 * 清的是 Pinia store，不只是 localStorage —— 只清 localStorage 的话顶栏还留着
 * 用户名和头像（看着像登录着），但页面数据全空，最容易让人以为「登录了却没登录」。
 */
async function forceLogout(message) {
  const [{ useUserStore }, { useCartStore }] = await Promise.all([
    import('@/stores/user'),
    import('@/stores/cart')
  ])
  useUserStore().logout()
  useCartStore().reset()
  ElMessage.error(message)
  if (router.currentRoute.value.path !== '/login') {
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
  }
}

/** 后端「未登录」业务码，和 AuthInterceptor 里的 CODE_UNAUTHORIZED 保持一致 */
const CODE_UNAUTHORIZED = 10002

request.interceptors.response.use(
  response => {
    const { code, message, data } = response.data
    if (code !== 0) {
      // 后端有的地方把「未登录」包成 HTTP 200 + code=10002（GlobalExceptionHandler），
      // 不按 401 处理的话只会弹一句提示，登录态却还留着，看着就是「我登录了却说没登录」。
      // 这里和真正的 401 合并成一条路：清 store、跳登录页。
      if (code === CODE_UNAUTHORIZED) {
        forceLogout(message || '登录已过期，请重新登录')
      } else {
        ElMessage.error(message || '请求失败')
      }
      return Promise.reject(new Error(message))
    }
    return data
  },
  error => {
    // silent：详情页的「是否买过 / 是否收藏」这类次要请求不该弹框打断浏览，
    // 失败当默认值处理，调用方自己 catch 就行
    if (error.config?.silent) return Promise.reject(error)

    if (error.response?.status === 401) {
      // 优先用后端给的原因：token 过期和账号被禁用都是 401，
      // 一律显示"登录已过期"会让人查不出为什么进不去
      forceLogout(error.response?.data?.message || '登录已过期，请重新登录')
    } else if (error.response?.status === 403) {
      ElMessage.error('没有权限')
    } else {
      ElMessage.error(error.response?.data?.message || '网络错误')
    }
    return Promise.reject(error)
  }
)

export default request
