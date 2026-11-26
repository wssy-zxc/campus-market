<template>
  <!-- 后台不再是独立整页，只占首页内容区的一块，顶栏和页脚还是前台的 -->
  <div class="admin-shell">
    <aside :class="['admin-shell__side', { 'is-collapse': isCollapse }]">
      <div class="admin-shell__side-head">
        <span class="admin-shell__side-title">{{ title }}</span>
        <el-tag v-if="isStudent" size="small" type="warning" effect="plain">学生</el-tag>
        <el-tag v-else size="small" type="danger" effect="plain">管理员</el-tag>
      </div>

      <nav class="admin-shell__nav">
        <router-link
          v-for="item in menus"
          :key="item.path"
          :to="item.path"
          :class="['admin-shell__nav-item', { 'is-active': isActive(item.path) }]"
        >
          <el-icon :size="16"><component :is="item.icon" /></el-icon>
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <button class="admin-shell__fold" type="button" @click="isCollapse = !isCollapse">
        <el-icon><Fold v-if="!isCollapse" /><Expand v-else /></el-icon>
        <span v-if="!isCollapse">收起菜单</span>
      </button>
    </aside>

    <section class="admin-shell__body">
      <header class="admin-shell__crumb">
        <router-link to="/" class="admin-shell__crumb-link">首页</router-link>
        <span class="admin-shell__crumb-sep">/</span>
        <span class="admin-shell__crumb-cur">{{ currentLabel }}</span>
      </header>

      <div class="admin-shell__content">
        <router-view />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import {
  DataAnalysis, Goods, List, Fold, Expand, ChatLineRound, Star, UserFilled,
  CircleCheck, Setting
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { ROLES } from '@/utils/constants'

const route = useRoute()
const userStore = useUserStore()
const isCollapse = ref(false)

const isStudent = computed(() => userStore.user?.role === ROLES.USER)
const isAdmin = computed(() => userStore.user?.role === ROLES.ADMIN)
const title = computed(() => (isStudent.value ? '我的集市' : '集市管理'))

/** 菜单按角色分：学生管自己的闲置和往来，管理员管平台 */
const menus = computed(() => {
  const list = [
    { path: '/admin', label: '数据看板', icon: DataAnalysis },
    { path: '/admin/products', label: '闲置管理', icon: Goods },
    { path: '/admin/product-audit', label: '闲置审核', icon: CircleCheck, admin: true },
    { path: '/admin/orders', label: '订单管理', icon: List },
    { path: '/admin/messages', label: '消息管理', icon: ChatLineRound, student: true },
    { path: '/admin/reviews', label: '评价管理', icon: Star },
    { path: '/admin/users', label: '用户管理', icon: UserFilled, admin: true },
    { path: '/admin/system', label: '系统管理', icon: Setting, admin: true }
  ]
  return list
    .filter((m) => (m.admin ? isAdmin.value : m.student ? isStudent.value : true))
    .map((m) => {
      // 学生进的是「我的评价」（收到的 / 我发出的），不是平台级「评价管理」
      if (m.path === '/admin/reviews' && isStudent.value) return { ...m, label: '我的评价' }
      return m
    })
})

/** 编辑页 /admin/product/12 也算「闲置管理」选中 */
function isActive(path) {
  if (path === '/admin') return route.path === '/admin'
  return route.path === path || route.path.startsWith(path + '/')
}

/** /admin/product/:id 不在 menus 里，回退到「闲置管理」 */
const currentLabel = computed(() => {
  const hit = menus.value.find((m) => isActive(m.path))
  return hit ? hit.label : '数据看板'
})
</script>

<style scoped>
/* 这一块是首页内容区里的一整块，宽度跟着 cm-wrap 走 */
.admin-shell {
  display: flex;
  align-items: flex-start;
  gap: var(--spacing-5);
  width: min(1180px, 100% - 48px);
  margin: var(--spacing-8) auto var(--spacing-10);
}

/* ===== side menu ===== */
.admin-shell__side {
  flex: none;
  width: 196px;
  padding: var(--spacing-4);
  background: var(--color-bg-card);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
  transition: width var(--duration-normal) var(--ease-default);
}
.admin-shell__side.is-collapse {
  width: 68px;
  padding: var(--spacing-3) var(--spacing-2);
}
.admin-shell__side-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  padding: 0 var(--spacing-2) var(--spacing-3);
  border-bottom: 1px solid var(--color-border-light);
  margin-bottom: var(--spacing-3);
}
.admin-shell__side.is-collapse .admin-shell__side-head {
  justify-content: center;
  padding: 0 0 var(--spacing-3);
}
.admin-shell__side-title {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
}
.admin-shell__side.is-collapse .admin-shell__side-title,
.admin-shell__side.is-collapse :deep(.el-tag) {
  display: none;
}

.admin-shell__nav {
  display: grid;
  gap: 2px;
}
.admin-shell__nav-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 9px var(--spacing-3);
  border-radius: var(--radius-md);
  font-size: var(--font-size-base);
  color: var(--color-text-regular);
  transition: background var(--duration-fast), color var(--duration-fast);
}
.admin-shell__nav-item:hover {
  background: var(--color-primary-50);
  color: var(--color-primary-500);
}
.admin-shell__nav-item.is-active {
  background: var(--grad-primary);
  color: #fff;
  font-weight: var(--font-weight-semibold);
}
.admin-shell__side.is-collapse .admin-shell__nav-item {
  justify-content: center;
  padding: 9px 0;
}
.admin-shell__side.is-collapse .admin-shell__nav-item span {
  display: none;
}

.admin-shell__fold {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  margin-top: var(--spacing-3);
  padding: 7px 0;
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-md);
  background: transparent;
  font-size: var(--font-size-xs);
  font-family: inherit;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all var(--duration-fast);
}
.admin-shell__fold:hover {
  border-color: var(--color-primary-300);
  color: var(--color-primary-500);
  background: var(--color-primary-50);
}

/* ===== body ===== */
.admin-shell__body {
  flex: 1;
  min-width: 0;
}
.admin-shell__crumb {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: var(--spacing-3);
  padding-left: 2px;
  font-size: var(--font-size-sm);
}
.admin-shell__crumb-link {
  color: var(--color-text-secondary);
}
.admin-shell__crumb-link:hover {
  color: var(--color-primary-500);
}
.admin-shell__crumb-sep {
  color: var(--color-border-dark);
}
.admin-shell__crumb-cur {
  color: var(--color-text-primary);
  font-weight: var(--font-weight-semibold);
}
.admin-shell__content {
  min-height: 420px;
}

@media (max-width: 880px) {
  .admin-shell {
    flex-direction: column;
    width: min(1180px, 100% - 32px);
  }
  .admin-shell__side {
    width: 100%;
  }
  .admin-shell__side.is-collapse {
    width: 100%;
  }
  .admin-shell__nav {
    grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  }
  .admin-shell__side.is-collapse .admin-shell__nav-item span {
    display: inline;
  }
  .admin-shell__fold {
    display: none;
  }
}
</style>
