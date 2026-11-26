<template>
  <div class="account-tabs">
    <router-link
      v-for="item in tabs"
      :key="item.path"
      :to="item.path"
      class="account-tabs__item"
      :class="{ 'is-active': active(item.path) }"
    >
      {{ item.label }}
      <span v-if="item.badge" class="account-tabs__badge">{{ item.badge }}</span>
    </router-link>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getUnreadCount } from '@/api/notification'

/**
 * 个人中心各页共用的横向导航。
 * 放在每个个人页面的顶部，省得从顶栏下拉里一层层找。
 * 未读数自己拉，省得每个页面都写一遍。
 */
const route = useRoute()
const unread = ref(0)

const tabs = computed(() => [
  { path: '/orders', label: '我的订单' },
  { path: '/favorites', label: '我的收藏' },
  { path: '/my-reviews', label: '我的评价' },
  { path: '/notifications', label: '消息中心', badge: unread.value },
  { path: '/profile', label: '账号设置' }
])

function active(path) {
  // 订单详情 /order/:id 也算「我的订单」，不然进详情后导航就全暗了
  if (path === '/orders' && route.path.startsWith('/order/')) return true
  return route.path === path
}

onMounted(async () => {
  try {
    const data = await getUnreadCount()
    unread.value = data?.count || 0
  } catch (e) {
    // 未读数拿不到不影响导航，静默降级
  }
})
</script>

<style scoped>
.account-tabs {
  display: flex;
  gap: 4px;
  background: var(--color-bg-card);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: 6px;
  margin-bottom: 20px;
  box-shadow: var(--shadow-sm);
  overflow-x: auto;
}
.account-tabs__item {
  position: relative;
  flex-shrink: 0;
  padding: 8px 18px;
  border-radius: var(--radius-md);
  font-size: 14px;
  color: var(--color-text-regular);
  text-decoration: none;
  transition: all 0.2s;
  white-space: nowrap;
}
.account-tabs__item:hover {
  background: var(--color-primary-50);
  color: var(--color-primary-500);
}
.account-tabs__item.is-active {
  background: var(--grad-primary);
  color: #fff;
  font-weight: 600;
}
.account-tabs__badge {
  display: inline-block;
  min-width: 16px;
  height: 16px;
  padding: 0 4px;
  margin-left: 6px;
  border-radius: 8px;
  background: var(--color-primary-500);
  color: #fff;
  font-size: 11px;
  line-height: 16px;
  text-align: center;
}
.account-tabs__item.is-active .account-tabs__badge {
  background: #fff;
  color: var(--color-primary-500);
}
</style>
