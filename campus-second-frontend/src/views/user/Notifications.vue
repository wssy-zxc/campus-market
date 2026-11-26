<template>
  <div class="notifications">
    <AccountTabs />

    <el-card shadow="never" class="notifications__card">
      <div class="notifications__bar">
        <el-radio-group v-model="activeType" size="small">
          <el-radio-button :value="0">全部</el-radio-button>
          <el-radio-button :value="1">订单通知</el-radio-button>
          <el-radio-button :value="2">系统消息</el-radio-button>
        </el-radio-group>
        <el-button text type="primary" size="small" :disabled="!unreadCount" @click="handleReadAll">
          全部标为已读
        </el-button>
      </div>

      <div class="notifications__list">
        <div
          v-for="item in filtered"
          :key="item.id"
          class="notice"
          :class="{ 'is-unread': item.isRead === 0 }"
          @click="openNotice(item)"
        >
          <el-icon :size="20" class="notice__icon"><component :is="iconOf(item.type)" /></el-icon>
          <div class="notice__body">
            <div class="notice__head">
              <span class="notice__title">{{ item.title }}</span>
              <span class="notice__time">{{ formatTime(item.createdAt) }}</span>
            </div>
            <div class="notice__content">{{ item.content }}</div>
          </div>
          <div class="notice__actions">
            <span v-if="item.isRead === 0" class="notice__dot"></span>
            <el-button text type="danger" size="small" @click.stop="handleDelete(item)">删除</el-button>
          </div>
        </div>

        <!-- 骨架行与真实消息行等高，返回时不再整片刷白 -->
        <template v-if="loading && !list.length">
          <div v-for="n in 4" :key="`sk-${n}`" class="notice notice--skeleton">
            <div class="not-sk-icon"></div>
            <div class="notice__body">
              <div class="notice__head">
                <div class="not-sk-line" style="width: 180px"></div>
                <div class="not-sk-line" style="width: 92px"></div>
              </div>
              <div class="not-sk-line" style="width: 68%"></div>
            </div>
          </div>
        </template>

        <el-empty v-else-if="!filtered.length" description="暂时没有消息" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Van, Bell, Ticket } from '@element-plus/icons-vue'
import AccountTabs from '@/components/AccountTabs.vue'
import {
  getNotifications, markNotificationRead, markAllNotificationsRead, deleteNotification
} from '@/api/notification'
import { readCache, writeCache } from '@/utils/viewCache'

const router = useRouter()

const loading = ref(true)
const list = ref([])
const activeType = ref(0)

/** 返回消息页时先用上次的结果铺满，再后台刷新 */
const CACHE_KEY = 'notifications'
const cached = readCache(CACHE_KEY)
if (cached) {
  list.value = cached
  loading.value = false
}

const filtered = computed(() =>
  activeType.value === 0 ? list.value : list.value.filter(n => n.type === activeType.value)
)

const unreadCount = computed(() => list.value.filter(n => n.isRead === 0).length)

const ICONS = { 1: Van, 2: Bell, 3: Ticket }

function iconOf(type) {
  return ICONS[type] || Bell
}

function formatTime(value) {
  if (!value) return ''
  return String(value).replace('T', ' ').slice(0, 16)
}

async function fetchList() {
  if (!list.value.length) loading.value = true
  try {
    list.value = (await getNotifications()) || []
    writeCache(CACHE_KEY, list.value)
  } finally {
    loading.value = false
  }
}

async function openNotice(item) {
  if (item.isRead === 0) {
    await markNotificationRead(item.id)
    item.isRead = 1
  }
  // 订单类消息带着站内路径，点进去就是那笔订单
  if (item.link) {
    router.push(item.link)
  }
}

async function handleReadAll() {
  await markAllNotificationsRead()
  list.value.forEach(n => { n.isRead = 1 })
  ElMessage.success('已全部标为已读')
}

async function handleDelete(item) {
  await ElMessageBox.confirm('确定删除这条消息？', '提示')
  await deleteNotification(item.id)
  list.value = list.value.filter(n => n.id !== item.id)
  writeCache(CACHE_KEY, list.value)
}

onMounted(fetchList)
</script>

<style scoped>
.notifications {
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px;
}
.notifications__card {
  border-radius: 14px;
  border: none;
}
.notifications__bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.notifications__list {
  min-height: 160px;
}
.notice {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 14px 16px;
  border-radius: 12px;
  border: 1px solid #f2f2f2;
  margin-bottom: 10px;
  cursor: pointer;
  transition: all 0.2s;
}
.notice:hover {
  border-color: #a9e3c6;
  background: #fffafb;
}
.notice.is-unread {
  background: #fff8fa;
}
.notice__icon {
  margin-top: 2px;
  color: var(--color-primary-500);
}
.notice__body {
  flex: 1;
  min-width: 0;
}
.notice__head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 4px;
}
.notice__title {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.notice__time {
  flex-shrink: 0;
  font-size: 12px;
  color: #bbb;
}
.notice__content {
  font-size: 13px;
  color: #777;
  line-height: 1.6;
  word-break: break-all;
}
.notice__actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}
.notice__dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--color-primary-500);
}

/* 加载占位 */
.notice--skeleton {
  pointer-events: none;
  cursor: default;
}
.notice--skeleton:hover {
  border-color: #f2f2f2;
  background: transparent;
}
.not-sk-icon {
  flex-shrink: 0;
  width: 20px;
  height: 20px;
  margin-top: 2px;
  border-radius: 6px;
  background: #f1ece4;
}
.not-sk-line {
  height: 12px;
  border-radius: 6px;
  background: #f1ece4;
  animation: not-sk-pulse 1.1s ease-in-out infinite;
}
@keyframes not-sk-pulse {
  50% { opacity: 0.55; }
}
</style>
