/**
 * 页面级数据缓存，用于「从详情页返回列表」这类场景。
 *
 * 单独放一个模块，而不是写在组件的 <script setup> 里：script setup 的顶层
 * 代码就是 setup() 函数体，每次组件挂载都会重新执行，变量也会重建，跨路由
 * 根本存不住东西。模块级变量的生命周期才是整页会话。
 */
const stores = new Map()

export function readCache(key) {
  return stores.get(key)
}

export function writeCache(key, data) {
  stores.set(key, data)
}

export function dropCache(key) {
  stores.delete(key)
}
