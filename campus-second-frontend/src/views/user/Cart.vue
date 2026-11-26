<template>
  <div class="cart">
    <h1>我的购物车</h1>

    <div class="cart__content">
      <template v-if="cartStore.items.length">
        <!-- 表头 -->
        <div class="cart__header">
          <span class="cart__header-check"></span>
          <span class="cart__header-info">闲置信息</span>
          <span class="cart__header-price">价格</span>
          <span class="cart__header-op">操作</span>
        </div>

        <!-- 闲置列表 -->
        <div class="cart__list">
          <div
            v-for="item in cartStore.items"
            :key="item.id"
            class="cart__item"
            :class="{ 'is-selected': selectedIds.includes(item.id) }"
          >
            <el-checkbox
              :model-value="selectedIds.includes(item.id)"
              @change="() => toggleItem(item.id)"
            />
            <div class="cart__product" @click="$router.push(`/product/${item.productId}`)">
              <img :src="item.product?.image || placeholderImg" class="cart__img" />
              <div class="cart__product-info">
                <span class="cart__name">{{ item.product?.name }}</span>
                <span v-if="item.product?.stock === 0" class="cart__stock-warn">已被买走</span>
                <span v-else class="cart__stock-onsale">在售</span>
              </div>
            </div>
            <div class="cart__price">
              <PriceTag :price="item.product?.price" />
            </div>
            <div class="cart__op">
              <el-button type="danger" text size="small" @click="handleDelete(item.id)">
                删除
              </el-button>
            </div>
          </div>
        </div>

        <!-- 底部操作栏 -->
        <div class="cart__footer">
          <div class="cart__footer-left">
            <el-checkbox
              :model-value="isAllSelected"
              @change="handleToggleAll"
            >
              全选
            </el-checkbox>
            <el-button
              v-if="selectedIds.length"
              text
              type="danger"
              size="small"
              @click="handleBatchDelete"
            >
              删除选中 ({{ selectedIds.length }})
            </el-button>
          </div>
          <div class="cart__footer-right">
            <div class="cart__summary">
              已选 <strong class="cart__count">{{ selectedIds.length }}</strong> 件，合计：
              <PriceTag :price="totalAmount" size="lg" />
            </div>
            <el-button
              class="cart__checkout-btn"
              size="large"
              :disabled="!selectedIds.length"
              @click="goCheckout"
            >
              去结算
            </el-button>
          </div>
        </div>
      </template>

      <!-- 骨架行与真实行等高，替掉整片白遮罩 -->
      <template v-else-if="loading">
        <div class="cart__header">
          <span class="cart__header-check"></span>
          <span class="cart__header-info">闲置信息</span>
          <span class="cart__header-price">价格</span>
          <span class="cart__header-op">操作</span>
        </div>
        <div class="cart__list">
          <div v-for="n in 3" :key="`sk-${n}`" class="cart__item">
            <span class="cart__header-check cart-sk-dot"></span>
            <div class="cart__product">
              <div class="cart__img cart-sk-img"></div>
              <div class="cart__product-info">
                <div class="cart-sk-line" style="width: 180px"></div>
                <div class="cart-sk-line" style="width: 64px"></div>
              </div>
            </div>
            <div class="cart__price">
              <div class="cart-sk-line" style="width: 60px; margin: 0 auto"></div>
            </div>
            <div class="cart__op">
              <div class="cart-sk-line" style="width: 40px; margin: 0 auto"></div>
            </div>
          </div>
        </div>
      </template>

      <el-empty v-else description="购物车还是空的">
        <el-button class="cart__go-shop" @click="$router.push('/')">去逛逛</el-button>
      </el-empty>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import PriceTag from '@/components/PriceTag.vue'

const router = useRouter()
const cartStore = useCartStore()
// 购物车数据在 store 里，从详情页返回时已经有了，这时不必再亮加载态
const loading = ref(!cartStore.items.length)
const selectedIds = ref([])

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="60" height="60" fill="%23f0f0f0"><rect width="60" height="60"/></svg>'
)

const totalAmount = computed(() => {
  return cartStore.items
    .filter(item => selectedIds.value.includes(item.id))
    .reduce((sum, item) => sum + (item.product?.price || 0), 0)
})

const isAllSelected = computed(() =>
  cartStore.items.length > 0 && selectedIds.value.length === cartStore.items.length
)

function toggleItem(id) {
  const idx = selectedIds.value.indexOf(id)
  if (idx > -1) {
    selectedIds.value = selectedIds.value.filter(i => i !== id)
  } else {
    selectedIds.value = [...selectedIds.value, id]
  }
}

function handleToggleAll() {
  if (isAllSelected.value) {
    selectedIds.value = []
  } else {
    selectedIds.value = cartStore.items.map(i => i.id)
  }
}

async function handleDelete(id) {
  await ElMessageBox.confirm('确定删除该闲置？', '提示', { type: 'warning' })
  await cartStore.removeItem(id)
  selectedIds.value = selectedIds.value.filter(i => i !== id)
  ElMessage.success('已删除')
}

async function handleBatchDelete() {
  await ElMessageBox.confirm(`确定删除选中的 ${selectedIds.value.length} 件闲置？`, '提示', { type: 'warning' })
  for (const id of [...selectedIds.value]) {
    await cartStore.removeItem(id)
  }
  selectedIds.value = []
  ElMessage.success('已删除')
}

function goCheckout() {
  router.push({ path: '/checkout', query: { ids: selectedIds.value.join(',') } })
}

onMounted(async () => {
  try {
    await cartStore.fetchCart()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.cart {
  max-width: 1100px;
  margin: 0 auto;
  padding: var(--spacing-6);
}
.cart h1 {
  font-size: var(--font-size-2xl);
  margin-bottom: var(--spacing-6);
  color: #333;
}

/* 表头 */
.cart__header {
  display: flex;
  align-items: center;
  padding: 12px 20px;
  background: #fff;
  border-radius: 14px 14px 0 0;
  font-size: 13px;
  color: #999;
  gap: 16px;
}
.cart__header-check { width: 20px; }
.cart__header-info { flex: 1; }
.cart__header-price { width: 120px; text-align: center; }
.cart__header-op { width: 80px; text-align: center; }

/* 商品列表 */
.cart__list {
  background: #fff;
  border-radius: 0 0 14px 14px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
}
.cart__item {
  display: flex;
  align-items: center;
  padding: 16px 20px;
  gap: 16px;
  border-bottom: 1px solid #f8f8f8;
  transition: background 0.2s;
}
.cart__item:last-child { border-bottom: none; }
.cart__item:hover { background: var(--color-primary-50); }
.cart__item.is-selected { background: var(--color-primary-50); }

/* 商品信息 */
.cart__product {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 14px;
  cursor: pointer;
}
.cart__img {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 10px;
  border: 1px solid #f0f0f0;
  transition: transform 0.2s;
}
.cart__product:hover .cart__img { transform: scale(1.05); }
.cart__product-info {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.cart__name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
  line-height: 1.4;
}
.cart__stock-warn {
  font-size: 12px;
  color: #999;
  background: #f5f5f5;
  padding: 2px 8px;
  border-radius: 4px;
  width: fit-content;
}
.cart__stock-onsale {
  font-size: 12px;
  color: var(--color-primary-500);
  background: var(--color-primary-50);
  padding: 2px 8px;
  border-radius: 4px;
  width: fit-content;
}

/* 价格 */
.cart__price {
  width: 120px;
  text-align: center;
}

/* 操作 */
.cart__op {
  width: 80px;
  text-align: center;
}

/* 底部操作栏 */
.cart__footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  margin-top: 16px;
  background: #fff;
  border-radius: 14px;
  box-shadow: 0 2px 12px rgba(0,0,0,0.04);
  position: sticky;
  bottom: 16px;
}
.cart__footer-left {
  display: flex;
  align-items: center;
  gap: 16px;
}
.cart__footer-right {
  display: flex;
  align-items: center;
  gap: 24px;
}
.cart__summary {
  display: flex;
  align-items: center;
  gap: 6px;
  color: #666;
  font-size: 14px;
}
.cart__count {
  color: var(--color-primary-500);
  font-size: 18px;
}
.cart__checkout-btn {
  background: var(--grad-primary) !important;
  border: none !important;
  color: #fff !important;
  font-weight: 600;
  padding: 12px 36px;
  border-radius: 10px;
  font-size: 15px;
}
.cart__checkout-btn:disabled {
  background: #ddd !important;
}

/* 空状态 */
.cart__go-shop {
  background: var(--grad-primary) !important;
  border: none !important;
  color: #fff !important;
  font-weight: 600;
  border-radius: 10px;
}

/* 加载占位 */
.cart-sk-dot {
  display: block;
  height: 16px;
  border-radius: 4px;
  background: #f1ece4;
}
.cart-sk-img {
  background: #f1ece4;
  border-color: #f1ece4 !important;
  transform: none !important;
}
.cart-sk-line {
  height: 12px;
  border-radius: 6px;
  background: #f1ece4;
  animation: cart-sk-pulse 1.1s ease-in-out infinite;
}
@keyframes cart-sk-pulse {
  50% { opacity: 0.55; }
}
</style>
