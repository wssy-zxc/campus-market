<template>
  <div class="checkout">
    <h1>确认订单</h1>

    <!-- 一开始就把托管规则说清楚：付款不等于卖家拿到钱 -->
    <div class="checkout__escrow">
      <div class="checkout__escrow-title">平台资金托管</div>
      <div class="checkout__escrow-steps">
        <span>你付款 → 款项由平台保管</span>
        <span class="checkout__escrow-sep">|</span>
        <span>当面交付 → 你确认收到</span>
        <span class="checkout__escrow-sep">|</span>
        <span>平台放款给卖家</span>
      </div>
      <div class="checkout__escrow-tip">
        在你确认收到之前，钱一直在平台上，卖家拿不到，请不要私下转账。
      </div>
    </div>

    <el-card class="checkout__card">
      <template #header>交易信息</template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="联系方式" prop="contact">
          <el-input v-model="form.contact" placeholder="手机号 / 微信 / QQ，方便对方联系你" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" placeholder="选填，可约定见面时间" />
        </el-form-item>
      </el-form>
    </el-card>

    <el-card class="checkout__card">
      <template #header>闲置信息</template>
      <div v-for="item in items" :key="item.id" class="checkout__item">
        <img :src="item.product?.image || placeholderImg" class="checkout__img" />
        <div class="checkout__item-info">
          <span class="checkout__item-name">{{ item.product?.name }}</span>
          <span v-if="item.product?.tradePlace" class="checkout__item-place">
            交易地点：{{ item.product.tradePlace }}
          </span>
        </div>
        <PriceTag :price="item.product?.price || 0" />
      </div>
    </el-card>

    <div class="checkout__footer">
      <div class="checkout__summary">
        <div class="checkout__row">
          <span>共 {{ items.length }} 件</span>
        </div>
        <div class="checkout__row checkout__row--total">
          <span>应付</span>
          <PriceTag :price="payAmount" size="lg" />
        </div>
      </div>
      <el-button type="primary" size="large" :loading="submitting" @click="handleSubmit">
        提交订单
      </el-button>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useCartStore } from '@/stores/cart'
import { createOrder } from '@/api/order'
import { getCart } from '@/api/cart'
import { useUserStore } from '@/stores/user'
import PriceTag from '@/components/PriceTag.vue'

const route = useRoute()
const router = useRouter()
const cartStore = useCartStore()
const userStore = useUserStore()
const formRef = ref(null)
const submitting = ref(false)
const items = ref([])

const ids = computed(() => (route.query.ids || '').split(',').filter(Boolean).map(Number))
/** 详情页/首页「立即购买」直接结算，不走购物车页 */
const isBuyNow = computed(() => route.query.buyNow === '1')
const payAmount = computed(() =>
  items.value.reduce((sum, item) => sum + (item.product?.price || 0), 0)
)

const form = reactive({
  contact: '',
  remark: ''
})

const rules = {
  contact: [{ required: true, message: '请填写联系方式', trigger: 'blur' }]
}

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="50" height="50" fill="%23f0f0f0"><rect width="50" height="50"/></svg>'
)

/**
 * 结算页自己拿购物车数据，不去碰 store。
 *
 * 因为「立即购买」是直接结算，不该在顶栏购物车角标上留下件数；
 * 如果是走购物车页进来的（url 没带 buyNow），再把 store 一起刷新。
 */
async function loadItems() {
  try {
    const all = (await getCart()) || []
    items.value = all.filter(item => ids.value.includes(item.id))
  } catch (e) {
    console.warn('获取结算商品失败', e)
  }
  // 从购物车页进来的要把顶栏角标同步过来；立即购买则不动，免得角标凭空变红
  if (!isBuyNow.value) await cartStore.fetchCart()
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const data = await createOrder({
      cartIds: ids.value,
      contact: form.contact,
      remark: form.remark
    })
    await cartStore.fetchCart()
    ElMessage.success('下单成功，请完成支付')
    router.push(`/order/${data.id}`)
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  if (!ids.value.length) {
    router.replace('/cart')
    return
  }
  await loadItems()
  // 联系方式默认带出账号手机号，省得再填
  form.contact = userStore.user?.phone || ''
})
</script>

<style scoped>
.checkout {
  max-width: 800px;
  margin: 0 auto;
  padding: var(--spacing-6);
}
.checkout h1 {
  font-size: var(--font-size-2xl);
  margin-bottom: var(--spacing-6);
}
.checkout__card {
  margin-bottom: var(--spacing-6);
}
.checkout__escrow {
  padding: 16px 18px;
  margin-bottom: var(--spacing-6);
  border-radius: 12px;
  background: var(--color-bg-input);
  border: 1px solid var(--color-border);
}
.checkout__escrow-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 10px;
}
.checkout__escrow-steps {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  color: var(--color-primary-600);
}
.checkout__escrow-sep {
  color: var(--color-text-placeholder);
}
.checkout__escrow-tip {
  margin-top: 8px;
  font-size: 12px;
  color: var(--color-text-secondary);
  line-height: 1.5;
}
.checkout__item {
  display: flex;
  align-items: center;
  gap: var(--spacing-4);
  padding: var(--spacing-3) 0;
}
.checkout__item + .checkout__item {
  border-top: var(--border-light);
}
.checkout__img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.checkout__item-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.checkout__item-name {
  color: var(--color-text-primary);
}
.checkout__item-place {
  font-size: 12px;
  color: var(--color-text-secondary);
}
.checkout__footer {
  display: flex;
  justify-content: flex-end;
  align-items: flex-end;
  gap: var(--spacing-6);
  padding: var(--spacing-6) 0;
}
.checkout__summary {
  text-align: right;
}
.checkout__row {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: var(--spacing-3);
  font-size: var(--font-size-sm);
  color: var(--color-text-regular);
  margin-bottom: 4px;
}
.checkout__row--total {
  font-size: var(--font-size-base);
  color: var(--color-text-primary);
  font-weight: var(--font-weight-medium);
}
</style>
