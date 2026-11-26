import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import * as cartApi from '@/api/cart'

export const useCartStore = defineStore('cart', () => {
  const items = ref([])

  /** 购物车闲置件数，给顶部导航角标用 */
  const totalCount = computed(() => items.value.length)

  async function fetchCart() {
    items.value = (await cartApi.getCart()) || []
  }

  async function removeItem(id) {
    await cartApi.removeCartItem(id)
    await fetchCart()
  }

  /** 退出登录时清空，否则顶栏角标会留着上一个账号的件数 */
  function reset() {
    items.value = []
  }

  return { items, totalCount, fetchCart, removeItem, reset }
})
