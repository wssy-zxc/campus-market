import { createRouter, createWebHistory } from 'vue-router'
import { getToken, getUser } from '@/utils/auth'
import { canManage, isAdmin, isStudent, adminHome } from '@/utils/constants'

/**
 * 页面组件统一在这里声明懒加载函数，routes 只引用这里的键。
 *
 * 集中声明有两个好处：
 *   1. 路由表读起来清楚，一眼能看出有哪些页面；
 *   2. 首屏加载完之后可以一次性预取（见 prefetchRoutes），
 *      这样点进没用过的页面时不用现场下载+编译，也就不会卡一下。
 */
const views = {
  // 用户端
  Login: () => import('@/views/user/Login.vue'),
  Register: () => import('@/views/user/Register.vue'),
  UserLayout: () => import('@/layouts/UserLayout.vue'),
  Home: () => import('@/views/user/Home.vue'),
  ProductDetail: () => import('@/views/user/ProductDetail.vue'),
  Cart: () => import('@/views/user/Cart.vue'),
  Checkout: () => import('@/views/user/Checkout.vue'),
  Orders: () => import('@/views/user/Orders.vue'),
  OrderDetail: () => import('@/views/user/OrderDetail.vue'),
  Chat: () => import('@/views/user/Chat.vue'),
  Profile: () => import('@/views/user/Profile.vue'),
  Favorites: () => import('@/views/user/Favorites.vue'),
  MyReviews: () => import('@/views/user/MyReviews.vue'),
  Notifications: () => import('@/views/user/Notifications.vue'),

  // 后台（学生 / 管理员）
  AdminLayout: () => import('@/layouts/AdminLayout.vue'),
  Dashboard: () => import('@/views/admin/Dashboard.vue'),
  ProductList: () => import('@/views/admin/ProductList.vue'),
  ProductEdit: () => import('@/views/admin/ProductEdit.vue'),
  ProductAudit: () => import('@/views/admin/ProductAudit.vue'),
  OrderList: () => import('@/views/admin/OrderList.vue'),
  MessageList: () => import('@/views/admin/MessageList.vue'),
  ReviewList: () => import('@/views/admin/ReviewList.vue'),
  UserList: () => import('@/views/admin/UserList.vue'),
  SystemManage: () => import('@/views/admin/SystemManage.vue')
}

/** 后台页面只在已登录时才预取，避免普通用户也被下载 echarts 这类重依赖 */
const USER_VIEWS = ['Login', 'Register', 'UserLayout', 'Home', 'ProductDetail', 'Cart', 'Checkout', 'Orders', 'OrderDetail', 'Chat', 'Profile', 'Favorites', 'MyReviews', 'Notifications']
const MANAGE_VIEWS = ['AdminLayout', 'Dashboard', 'ProductList', 'ProductEdit', 'ProductAudit', 'OrderList', 'MessageList', 'ReviewList', 'UserList', 'SystemManage']

const routes = [
  // ---- 登录注册（独立页面，无导航栏）----
  {
    path: '/login',
    name: 'Login',
    component: views.Login,
    meta: { guest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: views.Register,
    meta: { guest: true }
  },

  // ---- 用户端 ----
  {
    path: '/',
    component: views.UserLayout,
    children: [
      { path: '', name: 'Home', component: views.Home },
      { path: 'product/:id', name: 'ProductDetail', component: views.ProductDetail },
      { path: 'cart', name: 'Cart', component: views.Cart, meta: { auth: true } },
      { path: 'checkout', name: 'Checkout', component: views.Checkout, meta: { auth: true } },
      { path: 'orders', name: 'Orders', component: views.Orders, meta: { auth: true } },
      { path: 'order/:id', name: 'OrderDetail', component: views.OrderDetail, meta: { auth: true } },
      { path: 'profile', name: 'Profile', component: views.Profile, meta: { auth: true } },
      { path: 'favorites', name: 'Favorites', component: views.Favorites, meta: { auth: true } },
      { path: 'my-reviews', name: 'MyReviews', component: views.MyReviews, meta: { auth: true } },
      { path: 'notifications', name: 'Notifications', component: views.Notifications, meta: { auth: true } },
      { path: 'chat/:id?', name: 'Chat', component: views.Chat, meta: { auth: true } },

      // ---- 后台：挂在首页框架下，顶栏和页脚照旧，只换内容区 ----
      // meta.student = 学生自己的页面（消息/评价）；meta.admin = 只有管理员能进
      {
        path: 'admin',
        component: views.AdminLayout,
        meta: { auth: true, manage: true },
        children: [
          { path: '', name: 'Dashboard', component: views.Dashboard },
          { path: 'products', name: 'ProductList', component: views.ProductList },
          { path: 'product/:id?', name: 'ProductEdit', component: views.ProductEdit },
          { path: 'product-audit', name: 'ProductAudit', component: views.ProductAudit, meta: { admin: true } },
          { path: 'orders', name: 'OrderList', component: views.OrderList },
          { path: 'messages', name: 'MessageList', component: views.MessageList, meta: { student: true } },
          { path: 'reviews', name: 'ReviewList', component: views.ReviewList },
          { path: 'users', name: 'UserList', component: views.UserList, meta: { admin: true } },
          { path: 'system', name: 'SystemManage', component: views.SystemManage, meta: { admin: true } }
        ]
      }
    ]
  },

  // ---- 兜底 ----
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  // keep scroll position on query-only changes (category / keyword filter)
  // back/forward restores saved position; page navigation starts at top
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return { ...savedPosition, behavior: 'instant' }
    if (to.path === from.path) return false
    return { top: 0, behavior: 'instant' }
  }
})

router.beforeEach((to, from, next) => {
  const token = getToken()
  const user = getUser() || {}
  const role = user.role

  if (to.meta.auth && !token) {
    return next({ path: '/login', query: { redirect: to.fullPath } })
  }
  // 后台只放行已登录用户（学生和管理员）
  if (to.meta.manage && !canManage(role)) {
    return next('/')
  }
  // 后台内部再分一层：管理员没有「消息/评价」——那些是学生之间的私事；
  // 学生没有「用户管理/闲置审核/系统管理」。
  // 数据看板两边都有：学生看自己的闲置，管理员看平台整体。
  if (to.meta.admin && !isAdmin(role)) {
    return next(adminHome(role))
  }
  if (to.meta.student && !isStudent(role)) {
    return next(adminHome(role))
  }
  // 已登录就别再进登录/注册页了：有后台权限的回后台，否则回前台首页
  if (to.meta.guest && token) {
    return next(canManage(role) ? adminHome(role) : '/')
  }
  next()
})

/** 已经预取过的页面名，避免重复请求（比如登录前后各调一次 prefetchRoutes） */
const prefetched = new Set()

/**
 * 预取还没加载的页面代码，点进去就不用等。
 *
 * @param {{immediate?: boolean}} [options] immediate=true 时立刻开始下载（不排队等空闲），
 *        用于「刚登录完马上要进后台」这种马上就要用的场景。
 * @returns {Promise<void>} 全部预取完成（失败也 resolve）
 */
export function prefetchRoutes({ immediate = false } = {}) {
  const user = getUser() || {}
  const names = canManage(user.role) ? [...USER_VIEWS, ...MANAGE_VIEWS] : USER_VIEWS

  const load = () => Promise.all(
    names.map(name => {
      if (prefetched.has(name)) return Promise.resolve()
      prefetched.add(name)
      return views[name]().catch(() => prefetched.delete(name))
    })
  )

  if (immediate) return load()

  if (typeof window.requestIdleCallback === 'function') {
    window.requestIdleCallback(() => { load() }, { timeout: 3000 })
  } else {
    setTimeout(() => { load() }, 1000)
  }
  return Promise.resolve()
}

export default router
