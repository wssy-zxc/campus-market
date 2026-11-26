<template>
  <div class="user-list">
    <div class="user-list__header">
      <h2>用户管理</h2>
      <div class="user-list__actions">
        <SearchBar v-model="keyword" placeholder="搜索用户名或手机号" @search="handleSearch" />
        <el-button :icon="Refresh" @click="loadAll">刷新</el-button>
      </div>
    </div>

    <!-- 分类：一眼看出谁是学生、谁是管理员。数字跟着搜索关键字走 -->
    <el-radio-group v-model="activeRole" class="user-list__tabs" @change="handleSearch">
      <el-radio-button v-for="tab in ROLE_TABS" :key="tab.label" :value="tab.value">
        {{ tab.label }}
        <span class="user-list__count">{{ stats[tab.key] || 0 }}</span>
      </el-radio-button>
    </el-radio-group>

    <!-- 待上架的闲置在这儿提醒一句，顺手给个入口 -->
    <el-alert
      v-if="stats.pendingAudit > 0"
      class="user-list__alert"
      type="warning"
      :closable="false"
      show-icon
      :title="`有 ${stats.pendingAudit} 件闲置等待审核`"
    >
      <template #default>
        <el-button text type="primary" size="small" @click="goProductAudit">去闲置审核处理</el-button>
      </template>
    </el-alert>

    <el-card>
      <el-table v-loading="loading" :data="users" stripe>
        <el-table-column label="用户" min-width="180">
          <template #default="{ row }">
            <div class="user-list__cell">
              <el-avatar :size="32" :src="row.avatar || defaultAvatar" />
              <span :class="{ 'user-list__banned': isDisabled(row) }">{{ row.username }}</span>
              <el-tag v-if="row.id === currentUserId" size="small" effect="plain">我</el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="phone" label="手机号" width="130">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>

        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="ROLE_TAG_TYPES[row.role]" size="small" effect="light">
              {{ ROLE_LABELS[row.role] }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="账号状态" width="100">
          <template #default="{ row }">
            <el-tag :type="isDisabled(row) ? 'danger' : 'success'" size="small" effect="plain">
              {{ isDisabled(row) ? USER_STATUS_LABELS[USER_STATUS.DISABLED] : USER_STATUS_LABELS[USER_STATUS.NORMAL] }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="注册时间" width="150">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <div class="user-list__ops">
              <el-button text type="primary" size="small" @click="openDetail(row)">详情</el-button>

              <!-- 管理员账号不归用户管理管，避免互相禁用把平台管死 -->
              <template v-if="row.role !== ROLES.ADMIN">
                <el-button text type="warning" size="small" @click="handleResetPassword(row)">
                  重置密码
                </el-button>

                <el-divider direction="vertical" />

                <!-- 违规就禁用：账号和数据都留着，随时能启用回来 -->
                <el-popconfirm
                  v-if="!isDisabled(row)"
                  title="禁用后该账号将无法登录，已登录的也会立刻退出。确定？"
                  confirm-button-text="禁用"
                  confirm-button-type="danger"
                  width="260"
                  @confirm="handleStatus(row, USER_STATUS.DISABLED)"
                >
                  <template #reference>
                    <el-button text type="danger" size="small">禁用</el-button>
                  </template>
                </el-popconfirm>

                <el-popconfirm
                  v-else
                  title="恢复该账号的登录权限？"
                  confirm-button-text="启用"
                  @confirm="handleStatus(row, USER_STATUS.NORMAL)"
                >
                  <template #reference>
                    <el-button text type="success" size="small">启用</el-button>
                  </template>
                </el-popconfirm>
              </template>

              <span v-else class="user-list__muted">仅可查看</span>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="user-list__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>

    <!-- 用户详情：账号信息 + 一点交易概况，看得到但改不了 -->
    <el-dialog v-model="detailVisible" title="用户信息" width="460px">
      <div v-loading="detailLoading" class="user-list__detail">
        <div class="user-list__profile">
          <el-avatar :size="48" :src="detail.avatar || defaultAvatar" />
          <div class="user-list__profile-main">
            <div class="user-list__profile-name">{{ detail.username }}</div>
            <div class="user-list__profile-meta">
              <el-tag :type="ROLE_TAG_TYPES[detail.role]" size="small" effect="light">
                {{ ROLE_LABELS[detail.role] }}
              </el-tag>
              <el-tag
                :type="detail.status === USER_STATUS.DISABLED ? 'danger' : 'success'"
                size="small"
                effect="plain"
              >
                {{ USER_STATUS_LABELS[detail.status] || USER_STATUS_LABELS[USER_STATUS.NORMAL] }}
              </el-tag>
            </div>
          </div>
        </div>

        <el-descriptions :column="1" border>
          <el-descriptions-item label="用户 ID">{{ detail.id }}</el-descriptions-item>
          <el-descriptions-item label="手机号">{{ detail.phone || '—' }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ formatTime(detail.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="订单数">{{ detail.orderCount ?? 0 }} 单</el-descriptions-item>
          <el-descriptions-item label="累计消费">
            ¥ {{ Number(detail.totalSpent || 0).toFixed(2) }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listUsers, setUserStatus, getUserStats, getUserDetail, resetUserPassword } from '@/api/admin-user'
import { useUserStore } from '@/stores/user'
import {
  ROLES, ROLE_LABELS, USER_STATUS, USER_STATUS_LABELS
} from '@/utils/constants'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'

const router = useRouter()
const userStore = useUserStore()
const currentUserId = userStore.user?.id

const ROLE_TAG_TYPES = {
  [ROLES.USER]: 'info',
  [ROLES.ADMIN]: 'danger'
}

/** 分类标签。ALL_ROLES 只是「不限角色」的占位值，不会发给后端 */
const ALL_ROLES = -1
const ROLE_TABS = [
  { value: ALL_ROLES, label: '全部', key: 'total' },
  { value: ROLES.USER, label: '学生', key: 'userCount' },
  { value: ROLES.ADMIN, label: '管理员', key: 'adminCount' }
]

const defaultAvatar = '/default-avatar.svg'

const loading = ref(false)
const users = ref([])
const total = ref(0)
const stats = ref({})
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const activeRole = ref(ALL_ROLES)

/** 老数据 status 可能是 null，按正常处理，和后端 UserStatus.isNormal 保持一致 */
function isDisabled(row) {
  return row.status === USER_STATUS.DISABLED
}

function formatTime(time) {
  if (!time) return '—'
  return String(time).replace('T', ' ').slice(0, 16)
}

async function fetchUsers() {
  loading.value = true
  try {
    const data = await listUsers({
      keyword: keyword.value || undefined,
      role: activeRole.value === ALL_ROLES ? undefined : activeRole.value,
      page: page.value,
      size: size.value
    })
    users.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

/** 分类标签上的数字。和列表用同一个 keyword，保证数字和筛出来的人对得上 */
async function fetchStats() {
  try {
    stats.value = await getUserStats({ keyword: keyword.value || undefined })
  } catch (e) {
    // 统计挂了不该拖垮列表；但必须留痕，否则写错变量名也会被这里吃掉，界面只显示 0
    console.warn('[UserList] 统计接口不可用', e)
  }
}

function loadAll() {
  fetchUsers()
  fetchStats()
}

function handleSearch() {
  page.value = 1
  loadAll()
}

function handlePageChange(p) {
  page.value = p
  fetchUsers()
}

function goProductAudit() {
  router.push('/admin/product-audit')
}

async function handleStatus(row, status) {
  await setUserStatus(row.id, status)
  ElMessage.success(status === USER_STATUS.DISABLED ? '已禁用该账号' : '已恢复该账号')
  loadAll()
}

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref({})

async function openDetail(row) {
  detail.value = {}
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getUserDetail(row.id)
  } catch (e) {
    console.warn('[UserList] 详情接口不可用', e)
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

/**
 * 重置密码。改的是密码，用户原来那个就用不了了，所以这里先确认再动手，
 * 重置完把新密码明明白白显示出来，别让管理员自己都猜。
 */
async function handleResetPassword(row) {
  try {
    await ElMessageBox.confirm(
      `将把「${row.username}」的密码重置为平台默认密码，原密码立即失效。确定？`,
      '重置密码',
      { confirmButtonText: '重置', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  const password = await resetUserPassword(row.id)
  ElMessageBox.alert(
    `「${row.username}」的密码已重置为：${password}`,
    '重置成功',
    { confirmButtonText: '知道了' }
  )
}

onMounted(loadAll)
</script>

<style scoped>
.user-list__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-3);
  margin-bottom: var(--spacing-4);
}
.user-list__actions {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  flex-wrap: wrap;
}
.user-list__tabs {
  margin-bottom: var(--spacing-4);
}
.user-list__count {
  margin-left: 4px;
  font-size: var(--font-size-sm);
  opacity: 0.7;
}
.user-list__alert {
  margin-bottom: var(--spacing-4);
}
.user-list__cell {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
}
.user-list__muted {
  color: var(--color-text-secondary);
}
/* 操作列：一行放得下，别让按钮换行把行高撑成两截 */
.user-list__ops {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}
.user-list__ops :deep(.el-button) {
  margin-left: 0;
  padding: 0 6px;
}
.user-list__ops :deep(.el-divider--vertical) {
  margin: 0 2px;
}
.user-list__detail {
  min-height: 120px;
}
.user-list__profile {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  margin-bottom: var(--spacing-4);
}
.user-list__profile-main {
  min-width: 0;
}
.user-list__profile-name {
  font-weight: var(--font-weight-medium);
  margin-bottom: 4px;
}
.user-list__profile-meta {
  display: flex;
  gap: var(--spacing-2);
}
.user-list__banned {
  color: var(--color-text-secondary);
  text-decoration: line-through;
}
.user-list__pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--spacing-4);
}

/* 标题已由布局面包屑承担，这里的 h2 只作区块名 */
.user-list h2 {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
}
</style>
