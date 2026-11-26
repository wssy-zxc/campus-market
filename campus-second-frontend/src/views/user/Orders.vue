<template>
  <div class="orders">
    <AccountTabs />
    <h1>我的订单</h1>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange">
      <el-tab-pane label="全部" :name="-1" />
      <el-tab-pane label="待付款" :name="0" />
      <el-tab-pane label="待交付" :name="1" />
      <el-tab-pane label="已交付" :name="2" />
      <el-tab-pane label="已完成" :name="3" />
      <el-tab-pane label="已取消" :name="4" />
    </el-tabs>

    <div class="orders__list">
      <template v-if="orders.length">
        <el-card v-for="order in orders" :key="order.id" class="orders__item" shadow="hover">
          <div class="orders__item-header">
            <span class="orders__item-no">订单号：{{ order.orderNo }}</span>
            <div class="orders__item-tags">
              <el-tag
                v-if="order.refundStatus"
                :type="REFUND_TAG_TYPES[order.refundStatus]"
                size="small"
                effect="light"
              >
                {{ REFUND_LABELS[order.refundStatus] }}
              </el-tag>
              <!-- 钱还在平台上的单标一下，学生一眼知道卖家还没拿到钱 -->
              <el-tag
                v-if="order.status === 3 && !order.settleStatus"
                type="warning"
                size="small"
                effect="light"
              >
                待平台放款
              </el-tag>
              <OrderStatusTag :status="order.status" />
            </div>
          </div>
          <div class="orders__item-body">
            <div v-for="item in order.items" :key="item.id" class="orders__item-product">
              <img :src="item.productImage || placeholderImg" class="orders__item-img" />
              <div class="orders__item-info">
                <span>{{ item.productName }}</span>
                <span class="orders__item-qty">¥{{ item.price }}</span>
              </div>
            </div>
          </div>
          <div class="orders__item-footer">
            <span>合计：<PriceTag :price="order.totalAmount" /></span>
            <div>
              <el-button
                v-if="order.status === 0"
                type="danger"
                size="small"
                @click="$router.push(`/order/${order.id}`)"
              >
                去支付
              </el-button>
              <el-button
                v-if="order.status === 0 || order.status === 1"
                text
                type="danger"
                size="small"
                @click="handleCancel(order)"
              >
                取消订单
              </el-button>
              <span v-if="order.status === 2" class="orders__autoconfirm">
                交付满 7 天未确认，系统将自动确认收货
              </span>
              <el-button
                v-if="order.status === 2"
                text
                type="primary"
                size="small"
                @click="handleReceive(order)"
              >
                确认收到
              </el-button>
              <el-button
                v-if="order.status === 3 || order.status === 4"
                text
                type="danger"
                size="small"
                @click="handleDelete(order)"
              >
                删除订单
              </el-button>
              <el-button text type="primary" size="small" @click="$router.push(`/order/${order.id}`)">
                查看详情
              </el-button>
            </div>
          </div>
        </el-card>
      </template>

      <!-- 骨架卡与真实订单卡结构一致，高度不变，不会有白遮罩闪一下 -->
      <template v-else-if="loading">
        <el-card v-for="n in 3" :key="`sk-${n}`" class="orders__item orders__item--skeleton" shadow="never">
          <div class="orders__item-header">
            <div class="ord-sk-line" style="width: 210px"></div>
            <div class="ord-sk-line" style="width: 66px; height: 22px"></div>
          </div>
          <div class="orders__item-body">
            <div class="orders__item-product">
              <div class="orders__item-img ord-sk-img"></div>
              <div class="orders__item-info">
                <div class="ord-sk-line" style="width: 220px"></div>
                <div class="ord-sk-line" style="width: 96px"></div>
              </div>
            </div>
          </div>
          <div class="orders__item-footer">
            <div class="ord-sk-line" style="width: 130px"></div>
            <div class="ord-sk-line" style="width: 190px; height: 28px"></div>
          </div>
        </el-card>
      </template>

      <el-empty v-else description="暂无订单">
        <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
      </el-empty>
    </div>

    <div v-if="total > 0" class="orders__pagination">
      <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrders, cancelOrder, confirmReceive, deleteOrder } from '@/api/order'
import { REFUND_LABELS, REFUND_TAG_TYPES } from '@/utils/constants'
import AccountTabs from '@/components/AccountTabs.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import PriceTag from '@/components/PriceTag.vue'
import Pagination from '@/components/Pagination.vue'
import { readCache, writeCache } from '@/utils/viewCache'

const page = ref(1)
const size = ref(10)
const activeTab = ref(-1)

/** 返回订单页时先铺上次的结果，再后台刷新，避免列表先空一下 */
const CACHE_KEY = 'myOrders'
const currentKey = () => [activeTab.value, page.value].join('|')
const cached = readCache(CACHE_KEY)
const cacheHit = !!cached && cached.key === currentKey()

const loading = ref(!cacheHit)
const orders = ref(cacheHit ? cached.orders : [])
const total = ref(cacheHit ? cached.total : 0)

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="50" height="50" fill="%23f0f0f0"><rect width="50" height="50"/></svg>'
)

async function fetchOrders() {
  if (!orders.value.length) loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (activeTab.value !== -1) params.status = activeTab.value
    const data = await getOrders(params)
    orders.value = data.list
    total.value = data.total
    writeCache(CACHE_KEY, { key: currentKey(), orders: orders.value, total: total.value })
  } finally {
    loading.value = false
  }
}

function handleTabChange() {
  page.value = 1
  orders.value = []
  fetchOrders()
}

function handlePageChange(p) {
  page.value = p
  orders.value = []
  fetchOrders()
}

async function handleCancel(order) {
  const isPaid = order.status === 1
  await ElMessageBox.confirm(
    isPaid
      ? '该订单已付款，取消需卖家确认；若已收到商品请勿取消。确定提交取消申请？'
      : '确定取消该订单？',
    '提示'
  )
  await cancelOrder(order.id)
  ElMessage.success(isPaid ? '已提交取消申请，等待卖家确认' : '已取消')
  fetchOrders()
}

async function handleReceive(order) {
  await ElMessageBox.confirm(
    '确认已经当面收到东西、且没有问题？确认后平台会把款项结算给卖家。',
    '确认收到'
  )
  await confirmReceive(order.id)
  ElMessage.success('已确认收到，等待平台放款给卖家')
  fetchOrders()
}

async function handleDelete(order) {
  await ElMessageBox.confirm('确定删除该订单？删除后不可恢复。', '提示')
  await deleteOrder(order.id)
  ElMessage.success('已删除')
  fetchOrders()
}

onMounted(fetchOrders)
</script>

<style scoped>
.orders {
  max-width: 1080px;
  margin: 0 auto;
  padding: var(--spacing-6);
}
.orders h1 {
  font-size: var(--font-size-2xl);
  margin-bottom: var(--spacing-6);
}
.orders__list {
  min-height: 300px;
}
.orders__item {
  margin-bottom: var(--spacing-4);
}
.orders__item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-3);
  padding-bottom: var(--spacing-3);
  border-bottom: var(--border-light);
}
.orders__item-no {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
.orders__item-product {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  padding: var(--spacing-2) 0;
}
.orders__item-img {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.orders__item-info {
  flex: 1;
  display: flex;
  justify-content: space-between;
}
.orders__item-qty {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.orders__item-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: var(--spacing-3);
  padding-top: var(--spacing-3);
  border-top: var(--border-light);
}
.orders__autoconfirm {
  margin-right: var(--spacing-3);
  font-size: 12px;
  color: var(--color-warning-500, #c9922f);
}
.orders__pagination {
  display: flex;
  justify-content: center;
  margin-top: var(--spacing-6);
}

/* 加载占位 */
.orders__item--skeleton {
  pointer-events: none;
}
.ord-sk-img {
  width: 50px;
  height: 50px;
  border-radius: var(--radius-base);
  background: #f1ece4;
}
.ord-sk-line {
  height: 14px;
  border-radius: 6px;
  background: #f1ece4;
  animation: ord-sk-pulse 1.1s ease-in-out infinite;
}
@keyframes ord-sk-pulse {
  50% { opacity: 0.55; }
}
</style>
