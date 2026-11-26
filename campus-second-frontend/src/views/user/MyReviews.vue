<template>
  <div class="my-reviews">
    <AccountTabs />

    <el-card shadow="never" class="my-reviews__card">
      <div class="my-reviews__bar">
        <span class="my-reviews__title">我发出的评价</span>
      </div>

      <div v-loading="loading">
        <template v-if="reviews.length">
          <div v-for="review in reviews" :key="review.id" class="review-item">
            <div class="review-item__head">
              <div class="review-item__left">
                <el-rate :model-value="review.rating" disabled />
                <span class="review-item__product">评价了「{{ review.productTitle || `闲置 #${review.productId}` }}」</span>
              </div>
              <span class="review-item__time">{{ formatTime(review.createdAt) }}</span>
            </div>
            <p v-if="review.content" class="review-item__content">{{ review.content }}</p>
            <div v-if="review.reply" class="review-item__reply">
              <strong>卖家回复：</strong>{{ review.reply }}
              <span class="review-item__reply-time">（{{ formatTime(review.replyAt) }}）</span>
            </div>
          </div>
        </template>
        <el-empty v-else-if="!loading" description="你还没评价过任何闲置">
          <el-button type="primary" @click="$router.push('/orders')">去评价</el-button>
        </el-empty>
      </div>

      <div v-if="total > 0" class="my-reviews__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import AccountTabs from '@/components/AccountTabs.vue'
import Pagination from '@/components/Pagination.vue'
import { listMyReviews } from '@/api/review'

const loading = ref(false)
const reviews = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 16)
}

async function fetchReviews() {
  loading.value = true
  try {
    const data = await listMyReviews({ page: page.value, size: size.value })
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

onMounted(fetchReviews)
</script>

<style scoped>
.my-reviews {
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px;
}
.my-reviews__card {
  border-radius: 14px;
  border: none;
}
.my-reviews__bar {
  margin-bottom: 8px;
}
.my-reviews__title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}
.review-item {
  padding: 16px 0;
  border-bottom: 1px solid var(--color-border-light);
}
.review-item:last-child {
  border-bottom: none;
}
.review-item__head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.review-item__left {
  display: flex;
  align-items: center;
  gap: 12px;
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
  margin-top: 12px;
  padding: 12px;
  background: var(--color-bg-body);
  border-radius: var(--radius-base);
  color: var(--color-text-regular);
  font-size: var(--font-size-sm);
}
.review-item__reply-time {
  color: var(--color-text-secondary);
}
.my-reviews__pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
