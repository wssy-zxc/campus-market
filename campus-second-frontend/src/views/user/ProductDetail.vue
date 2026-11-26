<template>
  <div class="product-detail">
    <div class="product-detail__body">
      <el-skeleton v-if="loading" animated class="product-detail__skeleton">
        <template #template>
          <div class="sk-main">
            <el-skeleton-item variant="image" class="sk-image" />
            <div class="sk-info">
              <el-skeleton-item variant="h1" style="width: 55%" />
              <el-skeleton-item variant="text" style="width: 85%" />
              <el-skeleton-item variant="text" style="width: 70%" />
              <el-skeleton-item variant="text" style="width: 30%" />
            </div>
          </div>
        </template>
      </el-skeleton>
      <template v-else-if="product">
        <div class="product-detail__main">
          <div class="product-detail__image">
            <img :src="product.image || placeholderImg" :alt="product.name" />
          </div>
          <div class="product-detail__info">
            <h1>{{ product.name }}</h1>
            <p v-if="product.description" class="product-detail__desc">{{ product.description }}</p>
            <div class="product-detail__price">
              <PriceTag :price="product.price" size="xl" />
            </div>
            <div class="product-detail__stock">
              状态：<span :class="stockClass">{{ product.stock === 1 ? '在售' : '已售出' }}</span>
            </div>
            <div
              v-if="product.productCondition != null || product.originalPrice || product.tradePlace || product.canBargain === 1"
              class="product-detail__attrs"
            >
              <div v-if="product.productCondition != null" class="product-detail__attr">
                <span class="product-detail__attr-label">成色</span>
                <b>{{ conditionLabel(product.productCondition) }}</b>
              </div>
              <div v-if="product.originalPrice" class="product-detail__attr">
                <span class="product-detail__attr-label">入手价</span>
                <b>¥{{ product.originalPrice }}</b>
              </div>
              <div v-if="product.tradePlace" class="product-detail__attr">
                <span class="product-detail__attr-label">交易地点</span>
                <b>{{ product.tradePlace }}</b>
              </div>
              <div v-if="product.canBargain === 1" class="product-detail__attr">
                <span class="product-detail__attr-label">议价</span>
                <b>可小刀</b>
              </div>
            </div>
            <div class="product-detail__actions">
              <el-button
                type="primary"
                size="large"
                :disabled="soldOut"
                class="btn-cart"
                @click="handleAddCart"
              >
                加入购物车
              </el-button>
              <el-button
                type="danger"
                size="large"
                :disabled="soldOut"
                class="btn-buy"
                @click="handleBuyNow"
              >
                {{ soldOut ? '已被买走' : '立即购买' }}
              </el-button>
            </div>
            <div class="product-detail__actions product-detail__actions--secondary">
              <el-button size="large" class="btn-chat" @click="handleContact">
                <el-icon><ChatDotRound /></el-icon>
                联系发布者
              </el-button>
              <el-button
                size="large"
                class="btn-favorite"
                :type="favorited ? 'danger' : 'default'"
                :plain="!favorited"
                :loading="favoriteLoading"
                @click="handleToggleFavorite"
              >
                <el-icon>
                  <StarFilled v-if="favorited" />
                  <Star v-else />
                </el-icon>
                {{ favorited ? '已收藏' : '收藏' }}
              </el-button>
            </div>
          </div>
        </div>

        <!-- 评价区 -->
        <div class="product-detail__reviews">
          <div class="product-detail__reviews-header">
            <div class="product-detail__reviews-title">
              <h2>交易评价</h2>
              <span v-if="sellerAvgRating" class="product-detail__reviews-score">
                <el-rate :model-value="sellerAvgRating" disabled size="small" />
                <b>{{ sellerAvgRating }}</b>
                <i>发布者口碑 {{ sellerReviewCount }} 条</i>
              </span>
            </div>
            <el-button v-if="canReview" type="primary" plain @click="openReviewDialog">评价此闲置</el-button>
            <span v-else-if="userStore.isLoggedIn && userStore.user?.role === 0" class="product-detail__review-hint">购买后才能评价</span>
          </div>

          <div v-loading="sellerReviewsLoading" class="product-detail__reviews-list">
            <template v-if="sellerReviews.length">
              <div v-for="review in sellerReviews" :key="review.id" class="review-item">
                <div class="review-item__head">
                  <el-rate :model-value="review.rating" disabled />
                  <span class="review-item__time">{{ formatTime(review.createdAt) }}</span>
                </div>
                <p v-if="review.content" class="review-item__content">{{ review.content }}</p>
                <div class="review-item__source">
                  <img v-if="review.productImage" :src="review.productImage" alt="" />
                  <span>{{ review.productTitle || `闲置 #${review.productId}` }}</span>
                </div>
                <div v-if="review.reply" class="review-item__reply">
                  <strong>发布者回复：</strong>{{ review.reply }}
                </div>
              </div>
            </template>
            <el-empty v-else-if="!sellerReviewsLoading" description="暂无评价" :image-size="60" />
          </div>
        </div>

        <!-- 评价弹窗 -->
        <el-dialog v-model="reviewDialogVisible" title="评价闲置" width="480px">
          <div class="review-dialog">
            <div class="review-dialog__rating">
              <span>评分：</span>
              <el-rate v-model="reviewForm.rating" />
            </div>
            <el-input
              v-model="reviewForm.content"
              type="textarea"
              :rows="4"
              maxlength="500"
              show-word-limit
              placeholder="说说你的使用感受吧"
            />
          </div>
          <template #footer>
            <el-button @click="reviewDialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
          </template>
        </el-dialog>
      </template>
      <el-empty v-else description="商品不存在" />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ChatDotRound, Star, StarFilled } from '@element-plus/icons-vue'
import { getProduct } from '@/api/product'
import { addToCart } from '@/api/cart'
import { openConversation } from '@/api/message'
import { getFavoriteStatus, toggleFavorite } from '@/api/favorite'
import { listSellerReviews, createReview, checkPurchased } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'
import PriceTag from '@/components/PriceTag.vue'
import { CONDITION_LABELS } from '@/utils/constants'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

// 首帧就必须是加载态：product 还是 null 时若 loading 为 false，
// 会先闪一下「商品不存在」，再切到加载态，视觉上就是一闪
const loading = ref(true)
const product = ref(null)
// 收藏状态
const favorited = ref(false)
const favoriteLoading = ref(false)

// 评价
const reviewDialogVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewForm = ref({ rating: 5, content: '' })
// 是否买过该商品，决定能否评价（买了才能评价）
const hasPurchased = ref(false)
// 该发布者收到过的全部评价（跨闲置）。闲置卖掉就下架，口碑得靠这块留住。
const sellerReviews = ref([])
const sellerReviewsLoading = ref(false)

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="400" height="400" fill="%23f0f0f0"><rect width="400" height="400"/><text x="200" y="205" text-anchor="middle" fill="%23ccc" font-size="16">暂无图片</text></svg>'
)

const soldOut = computed(() => product.value?.stock === 0)

const stockClass = computed(() => {
  if (!product.value) return ''
  return product.value.stock === 0 ? 'is-empty' : 'is-onsale'
})

// 已登录买家且买过该商品才能评价
const canReview = computed(() => {
  if (!userStore.isLoggedIn) return false
  if (userStore.user?.role !== 0) return false // 普通用户
  return hasPurchased.value
})

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 16)
}

function conditionLabel(c) {
  return CONDITION_LABELS[c] != null ? CONDITION_LABELS[c] : ''
}

async function fetchProduct() {
  loading.value = true
  try {
    product.value = await getProduct(route.params.id)
  } catch (e) {
    // 接口报错或闲置已删除时保持 null，交给下面的空态展示
    product.value = null
  } finally {
    loading.value = false
  }
  // 这两个只在已登录时才有意义，失败也不该影响商品本身展示（接口标了 silent）
  fetchFavorite()
  fetchPurchased()
  fetchSellerReviews()
}

// 查当前买家是否买过该商品，决定评价按钮能否点
async function fetchPurchased() {
  if (!userStore.isLoggedIn || userStore.user?.role !== 0) return
  try {
    hasPurchased.value = await checkPurchased(route.params.id)
  } catch (e) {
    console.warn('查询购买状态失败', e)
  }
}

async function fetchFavorite() {
  if (!userStore.isLoggedIn) return
  try {
    const data = await getFavoriteStatus(route.params.id)
    favorited.value = !!data.favorited
  } catch (e) {
    console.warn('获取收藏状态失败', e)
  }
}

async function handleToggleFavorite() {
  if (!userStore.isLoggedIn) {
    router.push('/login')
    return
  }
  favoriteLoading.value = true
  try {
    const data = await toggleFavorite(route.params.id)
    favorited.value = !!data.favorited
    ElMessage.success(favorited.value ? '已收藏' : '已取消收藏')
  } finally {
    favoriteLoading.value = false
  }
}

// 该发布者的全部口碑。闲置卖掉就下架，评价只能靠卖家维度留住；
// 这里的条数必须和列表同源，否则会出现「计数 1、列表空」的矛盾。
async function fetchSellerReviews() {
  const sellerId = product.value?.ownerId
  if (!sellerId) return
  sellerReviewsLoading.value = true
  try {
    const data = await listSellerReviews(sellerId, { page: 1, size: 50 })
    sellerReviews.value = data.list || []
  } catch (e) {
    console.warn('获取发布者评价失败', e)
  } finally {
    sellerReviewsLoading.value = false
  }
}

// 发布者口碑均分：直接取 sellerReviews（该发布者的全部评价）平均
const sellerAvgRating = computed(() => {
  if (!sellerReviews.value.length) return 0
  const sum = sellerReviews.value.reduce((acc, r) => acc + (r.rating || 0), 0)
  return Math.round((sum / sellerReviews.value.length) * 10) / 10
})

const sellerReviewCount = computed(() => sellerReviews.value.length)

async function handleAddCart() {
  if (!userStore.isLoggedIn) {
    router.push('/login')
    return
  }
  await addToCart({ productId: product.value.id })
  ElMessage.success('已加入购物车')
  cartStore.fetchCart()
}

/**
 * 立即购买：加购后直接去结算，跳过购物车页。
 * 带 buyNow=1 让结算页别去刷顶栏购物车角标 —— 立即购买是直接结算，
 * 角标上冒出件数会让人以为商品还留在购物车里。
 */
async function handleBuyNow() {
  if (!userStore.isLoggedIn) {
    router.push('/login')
    return
  }
  const cart = await addToCart({ productId: product.value.id })
  router.push(`/checkout?ids=${cart.id}&buyNow=1`)
}

// 联系发布者：发起会话后跳到聊天页
async function handleContact() {
  if (!userStore.isLoggedIn) {
    router.push('/login')
    return
  }
  const conversation = await openConversation(product.value.id)
  router.push(`/chat/${conversation.id}`)
}

function openReviewDialog() {
  reviewForm.value = { rating: 5, content: '' }
  reviewDialogVisible.value = true
}

async function submitReview() {
  reviewSubmitting.value = true
  try {
    await createReview({
      productId: product.value.id,
      rating: reviewForm.value.rating,
      content: reviewForm.value.content
    })
    ElMessage.success('评价成功')
    reviewDialogVisible.value = false
    fetchSellerReviews()
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(() => {
  fetchProduct()
})
</script>

<style scoped>
.product-detail {
  max-width: 1000px;
  margin: 0 auto;
  padding: var(--spacing-6);
}
/* 加载时也留出和正文相当的高度，避免数据回来后页面被突然撑开 */
.product-detail__body {
  min-height: 560px;
}
.product-detail__skeleton .sk-main {
  display: grid;
  grid-template-columns: 400px 1fr;
  gap: var(--spacing-8);
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-8);
  box-shadow: var(--shadow-base);
}
.product-detail__skeleton .sk-image {
  width: 400px;
  height: 400px;
  border-radius: var(--radius-base);
}
.product-detail__skeleton .sk-info {
  display: flex;
  flex-direction: column;
  gap: var(--spacing-4);
  padding-top: var(--spacing-2);
}
.product-detail__main {
  display: grid;
  grid-template-columns: 400px 1fr;
  gap: var(--spacing-8);
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-8);
  box-shadow: var(--shadow-base);
}
.product-detail__image img {
  width: 400px;
  height: 400px;
  object-fit: cover;
  border-radius: var(--radius-base);
  background: var(--color-fill-2, #f1ece4);
}
.product-detail__info h1 {
  font-size: var(--font-size-2xl);
  margin-bottom: var(--spacing-4);
}
.product-detail__desc {
  color: var(--color-text-regular);
  margin-bottom: var(--spacing-6);
  line-height: 1.6;
}
.product-detail__price {
  margin-bottom: var(--spacing-4);
}
.product-detail__stock {
  margin-bottom: var(--spacing-4);
  color: var(--color-text-regular);
}
.is-empty { color: var(--color-text-secondary); }
.is-onsale { color: var(--color-success-500); }
.product-detail__attrs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 20px;
  margin-bottom: var(--spacing-4);
}
.product-detail__attr {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--font-size-sm);
  color: var(--color-text-regular);
}
.product-detail__attr b {
  color: var(--color-text-primary);
  font-weight: var(--font-weight-semibold);
}
.product-detail__attr-label {
  color: var(--color-text-secondary);
}
.product-detail__actions {
  margin-top: var(--spacing-6);
  display: flex;
  gap: 12px;
}
.product-detail__actions--secondary {
  margin-top: var(--spacing-3);
}
.btn-cart {
  background: var(--color-primary-500) !important;
  border: none !important;
  flex: 1;
}
.btn-cart:hover {
  background: var(--color-primary-600) !important;
}
.btn-buy {
  flex: 1;
}
.btn-chat {
  flex: 1;
}
.btn-favorite {
  flex: 1;
}
/* 评价区 */
.product-detail__reviews {
  margin-top: var(--spacing-8);
  background: var(--color-white);
  border-radius: var(--radius-md);
  padding: var(--spacing-6);
  box-shadow: var(--shadow-base);
}
.product-detail__reviews-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-4);
}
.product-detail__reviews-header h2 {
  font-size: var(--font-size-lg);
}
.product-detail__reviews-title {
  display: flex;
  align-items: center;
  gap: var(--spacing-4);
}
.product-detail__reviews-score {
  display: flex;
  align-items: center;
  gap: var(--spacing-2);
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
.product-detail__reviews-score b {
  color: var(--color-price);
  font-size: var(--font-size-base);
}
.product-detail__reviews-score i {
  font-style: normal;
}
.product-detail__reviews-list {
  margin-top: var(--spacing-2);
  min-height: 100px;
}
/* 来源闲置：用成交时的快照，闲置下架后依然看得出这条评价来自哪件东西 */
.review-item__source {
  display: flex;
  align-items: center;
  gap: var(--spacing-2);
  margin-top: var(--spacing-2);
  padding: var(--spacing-2) var(--spacing-3);
  background: var(--color-bg-body);
  border-radius: var(--radius-base);
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
.review-item__source img {
  width: 28px;
  height: 28px;
  object-fit: cover;
  border-radius: var(--radius-sm);
  flex: none;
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
.review-dialog__rating {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  margin-bottom: var(--spacing-4);
}
</style>
