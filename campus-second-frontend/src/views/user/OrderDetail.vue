<template>
  <div class="order-detail">
    <AccountTabs />

    <div class="order-detail__body">
      <template v-if="order">
        <!-- 待付款时把支付入口顶在最上面，不用往下找 -->
        <div v-if="order.status === 0" class="order-detail__paybar">
          <div>
            <span>订单待付款，应付 <b>¥{{ order.totalAmount }}</b></span>
            <div class="order-detail__paybar-tip">请在 15 分钟内完成支付，超时订单将自动取消，闲置会重新上架。</div>
          </div>
          <el-button type="danger" @click="payVisible = true">立即支付</el-button>
        </div>

        <!-- 资金托管进度：让学生随时知道钱在哪、卖家有没有拿到 -->
        <div v-if="order.status !== 4" class="escrow">
          <div class="escrow__title">
            <span>资金托管进度</span>
            <el-tag
              :type="settleTagType"
              size="small"
              effect="light"
            >
              {{ settleText }}
            </el-tag>
          </div>
          <div class="escrow__steps">
            <div
              v-for="(step, i) in TRADE_STEPS"
              :key="step.title"
              class="escrow__step"
              :class="{ 'is-done': i <= tradeStepIndex(order.status), 'is-current': i === tradeStepIndex(order.status) }"
            >
              <div class="escrow__dot">{{ i + 1 }}</div>
              <div class="escrow__text">
                <span class="escrow__step-title">{{ step.title }}</span>
                <span class="escrow__step-desc">{{ step.desc }}</span>
              </div>
            </div>
          </div>
          <div v-if="order.status === 2" class="escrow__hint">
            卖家已确认交付。交付满 7 天未确认收货，系统将自动确认收货。
          </div>
          <div v-if="order.status === 5" class="escrow__hint">
            已提交取消申请，等待卖家确认。若卖家已当面交货，将点「确认交付」继续交易。
          </div>
          <div v-if="order.settleTime" class="escrow__foot">
            放款时间：{{ formatTime(order.settleTime) }}
            <span v-if="order.settleNote">· {{ order.settleNote }}</span>
          </div>
        </div>

        <!-- 退款进度：申请中/被拒/已退款都摊开说清楚 -->
        <el-alert
          v-if="order.refundStatus"
          class="order-detail__alert"
          :type="refundAlertType"
          :closable="false"
          show-icon
          :title="refundTitle"
        >
          <div>{{ order.refundNote || '发布者正在处理你的申请，请留意站内消息。' }}</div>
          <div v-if="order.refundAt" class="order-detail__alert-time">
            时间：{{ formatTime(order.refundAt) }}
          </div>
        </el-alert>

        <el-card class="order-detail__card">
          <template #header>
            <div class="order-detail__header">
              <span>订单号：{{ order.orderNo }}</span>
              <OrderStatusTag :status="order.status" />
            </div>
          </template>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="联系方式">{{ order.contact }}</el-descriptions-item>
            <el-descriptions-item label="下单时间">{{ formatTime(order.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="备注">{{ order.remark || '无' }}</el-descriptions-item>
            <el-descriptions-item v-if="order.payTime" label="支付方式">
              {{ PAY_METHOD_LABELS[order.payMethod] || '在线支付' }}
            </el-descriptions-item>
            <el-descriptions-item v-if="order.payTime" label="支付时间">
              {{ formatTime(order.payTime) }}
            </el-descriptions-item>
            <el-descriptions-item v-if="order.shipTime" label="交付时间">
              {{ formatTime(order.shipTime) }}
            </el-descriptions-item>
            <el-descriptions-item label="资金状态">
              {{ settleText }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>

        <!-- 有纠纷时把平台的处理结论摊开，别让买家去猜 -->
        <el-alert
          v-if="order.disputeStatus"
          class="order-detail__alert"
          :type="order.disputeStatus === DISPUTE_STATUS.RESOLVED ? 'success' : 'warning'"
          :closable="false"
          show-icon
          :title="DISPUTE_LABELS[order.disputeStatus]"
        >
          <div>{{ order.disputeNote || '平台已介入，正在核实，请耐心等待处理结果。' }}</div>
          <div v-if="order.disputeAt" class="order-detail__alert-time">
            处理时间：{{ formatTime(order.disputeAt) }}
          </div>
        </el-alert>

        <el-card class="order-detail__card">
          <template #header>闲置明细</template>
          <div v-for="item in order.items" :key="item.id" class="order-detail__item">
            <img :src="item.productImage || placeholderImg" class="order-detail__img" />
            <div class="order-detail__item-info">
              <span>{{ item.productName }}</span>
              <span class="order-detail__item-price">¥{{ item.price }}</span>
            </div>
            <PriceTag :price="item.price" />
            <el-button
              v-if="order.status === 3"
              size="small"
              type="warning"
              plain
              @click="openReview(item)"
            >
              评价
            </el-button>
          </div>
        </el-card>

        <div class="order-detail__footer">
          <div class="order-detail__amount">
            <div class="order-detail__total">
              实付金额：<PriceTag :price="order.totalAmount" size="lg" />
            </div>
          </div>
          <div>
            <el-button v-if="order.status === 1" type="danger" plain @click="openRefund">
              申请退款
            </el-button>
            <el-button v-if="order.status === 2" type="danger" plain @click="openRefund">
              申请退货退款
            </el-button>
            <el-button
              v-if="canRequestDispute"
              type="warning"
              plain
              @click="handleRequestDispute"
            >
              申请平台介入
            </el-button>
            <el-button v-if="order.status === 1" type="danger" @click="handleCancel">
              取消订单
            </el-button>
            <el-button v-if="order.status === 2" type="primary" @click="handleReceive">
              确认收到
            </el-button>
            <el-button
              v-if="order.status === 3 || order.status === 4"
              type="danger"
              @click="handleDelete"
            >
              删除订单
            </el-button>
            <el-button @click="$router.push('/orders')">返回订单列表</el-button>
          </div>
        </div>
      </template>

      <!-- 骨架：托管进度 + 明细卡片的等高占位，替掉整屏白遮罩 -->
      <template v-else-if="loading">
        <div class="od-sk-card">
          <div class="od-sk-line" style="width: 148px; height: 16px"></div>
          <div class="od-sk-steps">
            <div v-for="n in 4" :key="`sk-step-${n}`" class="od-sk-step">
              <div class="od-sk-dot"></div>
              <div class="od-sk-line" style="width: 76px"></div>
            </div>
          </div>
        </div>
        <div class="od-sk-card">
          <div class="od-sk-line" style="width: 92px; height: 16px; margin-bottom: 18px"></div>
          <div class="od-sk-row">
            <div class="od-sk-img"></div>
            <div class="od-sk-lines">
              <div class="od-sk-line" style="width: 220px"></div>
              <div class="od-sk-line" style="width: 120px"></div>
            </div>
          </div>
          <div class="od-sk-row">
            <div class="od-sk-img"></div>
            <div class="od-sk-lines">
              <div class="od-sk-line" style="width: 180px"></div>
              <div class="od-sk-line" style="width: 140px"></div>
            </div>
          </div>
        </div>
      </template>

      <el-empty v-else description="订单不存在" />
    </div>

    <!-- 支付弹窗 -->
    <el-dialog v-model="payVisible" title="选择支付方式" width="440px" align-center>
      <div class="pay-methods">
        <div
          v-for="method in PAY_METHODS"
          :key="method.value"
          class="pay-method"
          :class="{ 'is-active': payMethod === method.value }"
          @click="payMethod = method.value"
        >
          <div class="pay-method__label">{{ method.label }}</div>
          <div class="pay-method__desc">{{ method.desc }}</div>
        </div>
      </div>
      <div class="pay-amount">应付金额：<b>¥{{ order?.totalAmount }}</b></div>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="danger" :loading="paySubmitting" @click="submitPay">确认支付</el-button>
      </template>
    </el-dialog>

    <!-- 退款申请弹窗 -->
    <el-dialog v-model="refundVisible" title="申请退款" width="480px" align-center>
      <el-form :model="refundForm" label-width="90px">
        <el-form-item label="退款类型">
          <el-radio-group v-model="refundForm.refundType">
            <el-radio :value="REFUND_TYPE.MONEY_ONLY">仅退款</el-radio>
            <el-radio v-if="order?.status === 2" :value="REFUND_TYPE.RETURN_GOODS">退货退款</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="申请原因">
          <el-input
            v-model="refundForm.reason"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="说明一下遇到的问题，卖家处理更快"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="danger" :loading="refundSubmitting" @click="submitRefund">提交申请</el-button>
      </template>
    </el-dialog>

    <!-- 评价弹窗 -->
    <el-dialog v-model="reviewVisible" title="评价闲置" width="480px">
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
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewSubmitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getOrderDetail, cancelOrder, confirmReceive, deleteOrder, payOrder, applyRefund, requestOrderDispute
} from '@/api/order'
import { createReview } from '@/api/review'
import {
  DISPUTE_STATUS, DISPUTE_LABELS, REFUND_STATUS, REFUND_TYPE, PAY_METHODS, PAY_METHOD_LABELS,
  TRADE_STEPS, tradeStepIndex
} from '@/utils/constants'
import AccountTabs from '@/components/AccountTabs.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import PriceTag from '@/components/PriceTag.vue'
import { readCache, writeCache } from '@/utils/viewCache'

const route = useRoute()
const router = useRouter()
/** 从订单列表返回时，同一笔订单直接用上次的数据铺住，再后台刷新 */
const CACHE_KEY = 'orderDetail'
const cached = readCache(CACHE_KEY)
const cacheHit = !!cached && cached.id === String(route.params.id)

const loading = ref(!cacheHit)
const order = ref(cacheHit ? cached.order : null)

// 放款由管理员手动执行：确认收货后订单已完成，钱仍留在平台，等管理员结算
const settleText = computed(() => {
  if (!order.value) return ''
  if (order.value.settleStatus) return '已放款给卖家'
  return order.value.status === 3 ? '待平台放款' : '平台托管中'
})

const settleTagType = computed(() => {
  if (!order.value) return 'info'
  if (order.value.settleStatus) return 'success'
  return order.value.status === 3 ? 'primary' : 'warning'
})

// 支付
const payVisible = ref(false)
const paySubmitting = ref(false)
const payMethod = ref('alipay')

// 退款
const refundVisible = ref(false)
const refundSubmitting = ref(false)
const refundForm = ref({ refundType: REFUND_TYPE.MONEY_ONLY, reason: '' })

// 评价
const reviewVisible = ref(false)
const reviewSubmitting = ref(false)
const reviewForm = ref({ rating: 5, content: '' })
const reviewTarget = ref(null)

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="50" height="50" fill="%23f0f0f0"><rect width="50" height="50"/></svg>'
)

/** 退款被拒、又还没找平台介入过，就可以申请介入 */
const canRequestDispute = computed(() => {
  const o = order.value
  if (!o) return false
  return o.refundStatus === REFUND_STATUS.REJECTED
    && (!o.disputeStatus || o.disputeStatus === DISPUTE_STATUS.NONE)
})

const refundTitle = computed(() => {
  const o = order.value
  if (!o?.refundStatus) return ''
  if (o.refundStatus === REFUND_STATUS.PENDING) return '退款申请处理中'
  if (o.refundStatus === REFUND_STATUS.REFUNDED) return '已退款'
  if (o.refundStatus === REFUND_STATUS.REJECTED) return '退款申请被拒绝'
  return '退款'
})

const refundAlertType = computed(() => {
  const status = order.value?.refundStatus
  if (status === REFUND_STATUS.REFUNDED) return 'success'
  if (status === REFUND_STATUS.REJECTED) return 'error'
  return 'warning'
})

function formatTime(time) {
  return time ? String(time).replace('T', ' ').substring(0, 19) : ''
}

async function fetchOrder() {
  if (!order.value) loading.value = true
  try {
    order.value = await getOrderDetail(route.params.id)
    writeCache(CACHE_KEY, { id: String(route.params.id), order: order.value })
  } finally {
    loading.value = false
  }
}

async function submitPay() {
  paySubmitting.value = true
  try {
    await payOrder(order.value.id, payMethod.value)
    ElMessage.success('支付成功')
    payVisible.value = false
    fetchOrder()
  } finally {
    paySubmitting.value = false
  }
}

function openRefund() {
  refundForm.value = {
    refundType: order.value.status === 2 ? REFUND_TYPE.RETURN_GOODS : REFUND_TYPE.MONEY_ONLY,
    reason: ''
  }
  refundVisible.value = true
}

async function submitRefund() {
  if (!refundForm.value.reason.trim()) {
    ElMessage.warning('请填写申请原因')
    return
  }
  refundSubmitting.value = true
  try {
    await applyRefund(order.value.id, {
      refundType: refundForm.value.refundType,
      reason: refundForm.value.reason.trim()
    })
    ElMessage.success('退款申请已提交，等待发布者处理')
    refundVisible.value = false
    fetchOrder()
  } finally {
    refundSubmitting.value = false
  }
}

async function handleRequestDispute() {
  const { value } = await ElMessageBox.prompt(
    '说明一下和对方沟通不下来的地方，平台会据此介入处理',
    '申请平台介入',
    { inputType: 'textarea', inputPlaceholder: '如：对方拒绝退款，但闲置确有问题' }
  )
  if (!value || !value.trim()) {
    ElMessage.warning('请填写申请说明')
    return
  }
  await requestOrderDispute(order.value.id, value.trim())
  ElMessage.success('已提交，平台会尽快处理')
  fetchOrder()
}

async function handleCancel() {
  const isPaid = order.value.status === 1
  await ElMessageBox.confirm(
    isPaid
      ? '该订单已付款，取消需卖家确认；若已收到商品请勿取消。确定提交取消申请？'
      : '确定取消该订单？取消后要重新下单才能购买。',
    '提示'
  )
  await cancelOrder(order.value.id)
  ElMessage.success(isPaid ? '已提交取消申请，等待卖家确认' : '已取消')
  fetchOrder()
}

async function handleReceive() {
  await ElMessageBox.confirm(
    '确认已经当面拿到东西、且没有问题？确认后平台会把托管中的款项结算给卖家，此操作不可撤销。',
    '确认收到'
  )
  await confirmReceive(order.value.id)
  ElMessage.success('已确认收到，等待平台放款给卖家')
  fetchOrder()
}

async function handleDelete() {
  await ElMessageBox.confirm('确定删除该订单？删除后不可恢复。', '提示')
  await deleteOrder(order.value.id)
  ElMessage.success('已删除')
  router.push('/orders')
}

function openReview(item) {
  reviewTarget.value = item
  reviewForm.value = { rating: 5, content: '' }
  reviewVisible.value = true
}

async function submitReview() {
  reviewSubmitting.value = true
  try {
    await createReview({
      productId: reviewTarget.value.productId,
      orderId: order.value.id,
      rating: reviewForm.value.rating,
      content: reviewForm.value.content
    })
    ElMessage.success('评价成功')
    reviewVisible.value = false
  } finally {
    reviewSubmitting.value = false
  }
}

onMounted(fetchOrder)
</script>

<style scoped>
.order-detail {
  max-width: 800px;
  margin: 0 auto;
  padding: 24px;
}
/* 加载与正文的最小高度一致，切页时页面不会抽动 */
.order-detail__body {
  min-height: 560px;
}

/* 加载占位 */
.od-sk-card {
  background: #fff;
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg, 12px);
  padding: 20px;
  margin-bottom: 16px;
}
.od-sk-steps {
  display: flex;
  gap: 16px;
  margin-top: 20px;
}
.od-sk-step {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}
.od-sk-dot {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: #f1ece4;
}
.od-sk-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 10px 0;
}
.od-sk-img {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  background: #f1ece4;
  flex-shrink: 0;
}
.od-sk-lines {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.od-sk-line {
  height: 12px;
  border-radius: 6px;
  background: #f1ece4;
  animation: od-sk-pulse 1.1s ease-in-out infinite;
}
@keyframes od-sk-pulse {
  50% { opacity: 0.55; }
}
.order-detail__paybar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  padding: 14px 18px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: linear-gradient(135deg, #fff1f5, #ffe9f0);
  border: 1px solid #ffd6e2;
  font-size: 14px;
  color: #333;
}
.order-detail__paybar b {
  color: var(--color-primary-500);
  font-size: 18px;
}
.order-detail__paybar-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #999;
}
.order-detail__card {
  border-radius: 14px;
  border: none;
  margin-bottom: 16px;
}
.escrow {
  padding: 16px 18px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: var(--color-bg-input);
  border: 1px solid var(--color-border);
}
.escrow__title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  margin-bottom: 14px;
}
.escrow__steps {
  display: flex;
  gap: 8px;
}
.escrow__step {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  text-align: center;
  opacity: 0.45;
}
.escrow__step.is-done {
  opacity: 1;
}
.escrow__dot {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  background: var(--color-white);
  border: 1px solid var(--color-border);
  color: var(--color-text-secondary);
}
.escrow__step.is-done .escrow__dot {
  background: var(--color-primary-500);
  border-color: var(--color-primary-500);
  color: #fff;
}
.escrow__step.is-current .escrow__dot {
  box-shadow: 0 0 0 3px var(--color-primary-100);
}
.escrow__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.escrow__step-title {
  font-size: 13px;
  color: var(--color-text-primary);
}
.escrow__step-desc {
  font-size: 12px;
  color: var(--color-text-secondary);
  line-height: 1.4;
}
.escrow__hint {
  margin-top: 14px;
  padding: 10px 12px;
  border-radius: 8px;
  background: #faf3e7;
  font-size: 12px;
  color: var(--color-warning-500, #c9922f);
}
.escrow__foot {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--color-border);
  font-size: 12px;
  color: var(--color-text-secondary);
}
.order-detail__alert {
  margin-bottom: 16px;
  border-radius: 12px;
}
.order-detail__alert-time {
  margin-top: 6px;
  font-size: 12px;
  opacity: 0.75;
}
.order-detail__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.order-detail__item {
  display: flex;
  align-items: center;
  gap: var(--spacing-4);
  padding: var(--spacing-3) 0;
}
.order-detail__item + .order-detail__item {
  border-top: var(--border-light);
}
.order-detail__img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.order-detail__item-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: var(--spacing-1);
}
.order-detail__item-price {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.order-detail__footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px 0 40px;
}
.order-detail__amount {
  text-align: left;
}
.order-detail__total {
  display: flex;
  align-items: center;
  gap: var(--spacing-2);
}
.pay-methods {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.pay-method {
  padding: 12px 16px;
  border-radius: 10px;
  border: 1px solid #eee;
  cursor: pointer;
  transition: all 0.2s;
}
.pay-method:hover {
  border-color: #a9e3c6;
}
.pay-method.is-active {
  border-color: var(--color-primary-500);
  background: #fff5f8;
}
.pay-method__label {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}
.pay-method__desc {
  font-size: 12px;
  color: #999;
  margin-top: 2px;
}
.pay-amount {
  margin-top: 16px;
  text-align: right;
  font-size: 14px;
  color: #666;
}
.pay-amount b {
  color: var(--color-primary-500);
  font-size: 20px;
}
.review-dialog__rating {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  margin-bottom: var(--spacing-4);
}
</style>
