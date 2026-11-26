<template>
  <div class="favorites">
    <AccountTabs />

    <el-card shadow="never" class="favorites__card">
      <div class="favorites__bar">
        <span class="favorites__title">
          我的收藏<span v-if="!loading">（{{ list.length }}）</span>
        </span>
      </div>

      <div class="favorites__grid">
        <div v-for="item in list" :key="item.id" class="fav-item">
          <div class="fav-item__img-wrap" @click="goDetail(item)">
            <img :src="item.product?.image || placeholderImg" class="fav-item__img" />
            <span v-if="stateOf(item)" class="fav-item__mask">{{ STATE_LABELS[stateOf(item)] }}</span>
          </div>
          <div class="fav-item__info">
            <div class="fav-item__name" @click="goDetail(item)">{{ displayName(item) }}</div>
            <PriceTag :price="item.product?.price || 0" />
          </div>
          <div class="fav-item__actions">
            <el-button
              type="danger"
              size="small"
              :disabled="!buyable(item)"
              @click="handleAddToCart(item)"
            >
              加入购物车
            </el-button>
            <el-button text size="small" @click="handleRemove(item)">取消收藏</el-button>
          </div>
        </div>

        <!-- 骨架卡等高占位，替掉整片白遮罩，避免返回时闪白 -->
        <template v-if="loading && !list.length">
          <div v-for="n in 4" :key="`sk-${n}`" class="fav-item fav-item--skeleton">
            <div class="fav-item__img-wrap fav-sk-img"></div>
            <div class="fav-item__info">
              <div class="fav-sk-line" style="width: 78%"></div>
              <div class="fav-sk-line" style="width: 46%"></div>
            </div>
            <div class="fav-item__actions">
              <div class="fav-sk-line" style="width: 92px; height: 24px"></div>
              <div class="fav-sk-line" style="width: 56px; height: 24px"></div>
            </div>
          </div>
        </template>
        <el-empty v-else-if="!list.length" description="还没有收藏任何商品" class="favorites__empty">
          <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
        </el-empty>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import AccountTabs from '@/components/AccountTabs.vue'
import PriceTag from '@/components/PriceTag.vue'
import { getFavorites, toggleFavorite } from '@/api/favorite'
import { addToCart } from '@/api/cart'
import { readCache, writeCache } from '@/utils/viewCache'
import { useCartStore } from '@/stores/cart'

const router = useRouter()
const cartStore = useCartStore()

const loading = ref(true)
const list = ref([])

/**
 * 收藏页缓存。从商品详情返回时组件会重新挂载，没有缓存的话这一刻列表是空的，
 * 页面高度会先塌成空态再撑开，看着就是「退出去闪一下」。
 */
const CACHE_KEY = 'favorites'
const cached = readCache(CACHE_KEY)
if (cached) {
  list.value = cached
  loading.value = false
}

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200" fill="%23f5f5f5"><rect width="200" height="200"/></svg>'
)

/** 卡片上的状态角标文案；空串表示还能买 */
const STATE_LABELS = { gone: '商品已删除', sold: '已售出', offline: '已下架' }

/**
 * 收藏卡片的不可买状态。售出优先于下架：东西已经卖出去了，比「暂时不卖」更根本。
 */
function stateOf(item) {
  const p = item.product
  if (!p || p.deletedAt) return 'gone'
  if (p.stock === 0) return 'sold'
  if (p.status !== 1) return 'offline'
  return ''
}

/** 能加购：商品还在、没卖出去、还上架 */
function buyable(item) {
  return stateOf(item) === ''
}

/** 能打开详情：已售出的详情页要能看（页面上会标「已售出」），下架的进不去 */
function openable(item) {
  const p = item.product
  return !!p && !p.deletedAt && p.status === 1
}

function displayName(item) {
  const p = item.product
  return !p || p.deletedAt ? '商品已删除' : p.name
}

async function fetchList() {
  if (!list.value.length) loading.value = true
  try {
    list.value = (await getFavorites()) || []
    writeCache(CACHE_KEY, list.value)
  } finally {
    loading.value = false
  }
}

function goDetail(item) {
  if (openable(item)) {
    router.push(`/product/${item.productId}`)
  }
}

async function handleAddToCart(item) {
  await addToCart({ productId: item.productId })
  cartStore.fetchCart()
  ElMessage.success('已加入购物车')
}

async function handleRemove(item) {
  await ElMessageBox.confirm('确定取消收藏？', '提示')
  await toggleFavorite(item.productId)
  ElMessage.success('已取消收藏')
  // 本地剔除即可，重新拉列表会让空白态闪一下
  list.value = list.value.filter(i => i.id !== item.id)
  writeCache(CACHE_KEY, list.value)
}

onMounted(fetchList)
</script>

<style scoped>
.favorites {
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px;
}
.favorites__card {
  border-radius: 14px;
  border: none;
}
.favorites__bar {
  margin-bottom: 16px;
}
.favorites__title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}
.favorites__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
  min-height: 160px;
}
.favorites__empty {
  grid-column: 1 / -1;
}
.fav-item {
  border: 1px solid var(--color-border-light);
  border-radius: 12px;
  overflow: hidden;
  transition: all 0.2s;
  background: var(--color-bg-card);
}
.fav-item:hover {
  border-color: var(--color-primary-300);
  box-shadow: var(--shadow-md);
}
.fav-item__img-wrap {
  position: relative;
  cursor: pointer;
}
.fav-item__img {
  width: 100%;
  aspect-ratio: 1 / 1;
  object-fit: cover;
  display: block;
}
.fav-item__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  font-size: 14px;
}
.fav-item__info {
  padding: 10px 12px 4px;
}
.fav-item__name {
  font-size: 14px;
  color: #333;
  line-height: 1.4;
  height: 40px;
  overflow: hidden;
  cursor: pointer;
  margin-bottom: 6px;
}
.fav-item__actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 12px 12px;
}

/* 加载占位 */
.fav-item--skeleton {
  pointer-events: none;
}
.fav-item--skeleton:hover {
  border-color: var(--color-border-light);
  box-shadow: none;
}
.fav-sk-img {
  width: 100%;
  aspect-ratio: 1 / 1;
  background: #f1ece4;
}
.fav-sk-line {
  height: 12px;
  border-radius: 6px;
  background: #f1ece4;
  margin-bottom: 8px;
  animation: fav-sk-pulse 1.1s ease-in-out infinite;
}
.fav-sk-line:last-child { margin-bottom: 0; }
@keyframes fav-sk-pulse {
  50% { opacity: 0.55; }
}
</style>
