<template>
  <div class="review-list">
    <el-card shadow="never">
      <template #header>
        <span>{{ isAdminView ? '评价管理' : '我的评价' }}</span>
      </template>

      <!-- 学生是买卖一体，评价分两个维度：收到的（作为卖家）/ 我发出的（作为买家） -->
      <el-tabs v-if="!isAdminView" v-model="activeTab" class="review-list__tabs">
        <el-tab-pane label="收到的评价" name="received" />
        <el-tab-pane label="我发出的评价" name="sent" />
      </el-tabs>

      <div v-loading="loading">
        <template v-if="reviews.length">
          <div v-for="review in reviews" :key="review.id" class="review-item">
            <div class="review-item__head">
              <div class="review-item__left">
                <el-rate :model-value="review.rating" disabled />
                <span class="review-item__product">
                  {{ isSentTab ? '评价了' : '来自' }}「{{ review.productTitle || `闲置 #${review.productId}` }}」
                </span>
              </div>
              <span class="review-item__time">{{ formatTime(review.createdAt) }}</span>
            </div>
            <p v-if="review.content" class="review-item__content">{{ review.content }}</p>
            <div v-if="review.reply" class="review-item__reply">
              <strong>{{ isSentTab ? '卖家回复：' : '已回复：' }}</strong>{{ review.reply }}
              <span class="review-item__reply-time">（{{ formatTime(review.replyAt) }}）</span>
            </div>
            <div v-if="!isSentTab" class="review-item__actions">
              <el-button
                size="small"
                :type="review.reply ? 'default' : 'primary'"
                @click="openReply(review)"
              >
                回复
              </el-button>
              <el-button
                v-if="review.reply"
                size="small"
                type="danger"
                plain
                @click="handleDeleteReply(review)"
              >
                删除回复
              </el-button>
              <el-button v-if="isAdminView" size="small" type="danger" plain @click="handleDelete(review)">
                删除评论
              </el-button>
            </div>
          </div>
        </template>
        <el-empty v-else-if="!loading" :description="isSentTab ? '你还没评价过任何闲置' : '暂无评价'" />
      </div>

      <div v-if="total > 0" class="review-list__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>

    <!-- 回复弹窗 -->
    <el-dialog v-model="replyVisible" :title="currentReview?.reply ? '修改回复' : '回复评价'" width="480px">
      <el-input
        v-model="replyText"
        type="textarea"
        :rows="4"
        maxlength="500"
        show-word-limit
        placeholder="输入回复内容"
      />
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="replySubmitting" @click="submitReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  listManageReviews,
  listMyReviews,
  replyReview,
  deleteReviewReply,
  deleteReview
} from '@/api/review'
import { useUserStore } from '@/stores/user'
import Pagination from '@/components/Pagination.vue'

const userStore = useUserStore()
// 只有管理员能删评论；卖家对自己的差评只能回复
const isAdminView = computed(() => userStore.user?.role === 1)
// 学生两个维度：received=收到的（卖家视角），sent=我发出的（买家视角）
const activeTab = ref('received')
const isSentTab = computed(() => !isAdminView.value && activeTab.value === 'sent')

const loading = ref(false)
const reviews = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const replyVisible = ref(false)
const replySubmitting = ref(false)
const replyText = ref('')
const currentReview = ref(null)

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 16)
}

async function fetchReviews() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    const data = isSentTab.value
      ? await listMyReviews(params)
      : await listManageReviews(params)
    reviews.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handlePageChange(p) {
  page.value = p
  fetchReviews()
}

function openReply(review) {
  currentReview.value = review
  replyText.value = review.reply || ''
  replyVisible.value = true
}

async function submitReply() {
  if (!replyText.value.trim()) {
    ElMessage.warning('回复内容不能为空')
    return
  }
  replySubmitting.value = true
  try {
    await replyReview(currentReview.value.id, replyText.value)
    ElMessage.success('回复成功')
    replyVisible.value = false
    fetchReviews()
  } finally {
    replySubmitting.value = false
  }
}

async function handleDeleteReply(review) {
  await ElMessageBox.confirm('确定删除这条回复？', '提示')
  await deleteReviewReply(review.id)
  ElMessage.success('回复已删除')
  fetchReviews()
}

async function handleDelete(review) {
  await ElMessageBox.confirm('确定删除这条评论？', '提示')
  await deleteReview(review.id)
  ElMessage.success('评论已删除')
  fetchReviews()
}

// 切换维度时回到第一页重新拉取
watch(activeTab, () => {
  page.value = 1
  fetchReviews()
})

onMounted(fetchReviews)
</script>

<style scoped>
.review-list__tabs {
  margin-bottom: var(--spacing-2);
}
.review-item {
  padding: var(--spacing-4) 0;
  border-bottom: var(--border-light);
}
.review-item:last-child {
  border-bottom: none;
}
.review-item__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-2);
}
.review-item__left {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
}
.review-item__product {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.review-item__time {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.review-item__content {
  color: var(--color-text-regular);
  line-height: 1.6;
}
.review-item__reply {
  margin-top: var(--spacing-3);
  padding: var(--spacing-3);
  background: var(--color-bg-body);
  border-radius: var(--radius-base);
  color: var(--color-text-regular);
  font-size: var(--font-size-sm);
}
.review-item__reply-time {
  color: var(--color-text-secondary);
}
.review-item__actions {
  margin-top: var(--spacing-3);
  display: flex;
  gap: var(--spacing-2);
}
.review-list__pagination {
  display: flex;
  justify-content: center;
  margin-top: var(--spacing-6);
}
</style>
