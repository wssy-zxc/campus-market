import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as authApi from '@/api/auth'
import { getChatUnreadCount } from '@/api/message'
import { getToken, setToken, removeToken, getUser, setUser, removeUser } from '@/utils/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(getToken() || '')
  const user = ref(getUser() || null)

  // unread private-chat count, shared so any message page can refresh the topbar badge instantly
  const chatUnread = ref(0)

  const isLoggedIn = computed(() => !!token.value)

  async function refreshChatUnread() {
    if (!token.value) {
      chatUnread.value = 0
      return
    }
    try {
      const data = await getChatUnreadCount()
      chatUnread.value = data?.count || 0
    } catch (e) {
      console.warn('load chat unread failed', e)
    }
  }

  async function login(form) {
    const data = await authApi.login(form)
    token.value = data.token
    user.value = data.user
    setToken(data.token)
    setUser(data.user)
  }

  /**
   * 注册。学生买卖一体，注册完后端就返回 token，这里顺手登入。
   *
   * @returns 后端原始响应，调用方据此判断有没有 token
   */
  async function register(form) {
    const data = await authApi.register(form)
    if (data?.token) {
      token.value = data.token
      user.value = data.user
      setToken(data.token)
      setUser(data.user)
    }
    return data
  }

  function logout() {
    token.value = ''
    user.value = null
    chatUnread.value = 0
    removeToken()
    removeUser()
  }

  // 更新当前用户信息（比如换头像、改店名后），并同步到本地缓存
  function updateUser(partial) {
    user.value = { ...user.value, ...partial }
    setUser(user.value)
  }

  return { token, user, chatUnread, isLoggedIn, login, register, logout, updateUser, refreshChatUnread }
})
