<template>
  <div class="order-list">
    <div class="order-list__header">
      <h2>订单管理</h2>
      <div class="order-list__filters">
        <el-select v-model="statusFilter" placeholder="订单状态" clearable @change="handleFilter">
          <el-option v-for="(val, key) in ORDER_STATUS_MAP" :key="key" :label="val.label" :value="Number(key)" />
        </el-select>
        <!-- 结算筛选是给管理员用的：一笔笔点放款前先筛出钱还在平台的 -->
        <el-select
          v-if="isAdmin"
          v-model="settleFilter"
          placeholder="资金结算"
          clearable
          @change="handleFilter"
        >
          <el-option label="待结算" :value="SETTLE_STATUS.PENDING" />
          <el-option label="已放款" :value="SETTLE_STATUS.SETTLED" />
        </el-select>
        <SearchBar v-model="orderNoKeyword" placeholder="搜索订单号" width="220px" @search="handleFilter" />
      </div>
    </div>

    <el-card>
      <el-table v-loading="loading" :data="orders" stripe>
        <el-table-column prop="orderNo" label="订单号" width="180" />
        <el-table-column label="联系方式" width="140">
          <template #default="{ row }">{{ row.contact }}</template>
        </el-table-column>
        <el-table-column label="金额" width="120">
          <template #default="{ row }"><PriceTag :price="row.totalAmount" /></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <OrderStatusTag :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="资金" width="110">
          <template #default="{ row }">
            <!-- 没付款的单钱还没进平台，不显示结算状态 -->
            <el-tag
              v-if="row.status !== 0 && row.status !== 4"
              :type="row.settleStatus ? 'success' : 'warning'"
              size="small"
              effect="plain"
            >
              {{ row.settleStatus ? '已放款' : '平台托管中' }}
            </el-tag>
            <span v-else class="order-list__muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="纠纷" width="110">
          <template #default="{ row }">
            <el-tag
              v-if="row.disputeStatus"
              :type="DISPUTE_TAG_TYPES[row.disputeStatus]"
              size="small"
              effect="plain"
            >
              {{ DISPUTE_LABELS[row.disputeStatus] }}
            </el-tag>
            <span v-else class="order-list__muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="退款" width="120">
          <template #default="{ row }">
            <el-tag
              v-if="row.refundStatus"
              :type="REFUND_TAG_TYPES[row.refundStatus]"
              size="small"
              effect="plain"
            >
              {{ REFUND_LABELS[row.refundStatus] }}
            </el-tag>
            <span v-else class="order-list__muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="下单时间" width="170">
          <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="340" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="viewDetail(row)">详情</el-button>
            <el-button
              v-if="row.refundStatus === REFUND_STATUS.PENDING"
              text
              type="warning"
              size="small"
              @click="openRefund(row)"
            >
              处理退款
            </el-button>
            <!-- 确认交付是卖家的动作，管理员不参与买卖，不该有 -->
            <el-button
              v-if="!isAdmin && (row.status === 1 || row.status === 5)"
              text
              type="success"
              size="small"
              @click="handleShip(row)"
            >
              确认交付
            </el-button>
            <!-- 买家申请取消待交付订单时，卖家确认没交货就同意取消 -->
            <el-button
              v-if="!isAdmin && row.status === 5"
              text
              type="danger"
              size="small"
              @click="handleAgreeCancel(row)"
            >
              同意取消
            </el-button>
            <!-- 放款：钱在平台，买家已确认收到，管理员才把这笔钱给卖家 -->
            <el-button
              v-if="isAdmin && row.status === 3 && !row.settleStatus"
              text
              type="warning"
              size="small"
              @click="openSettle(row)"
            >
              放款给卖家
            </el-button>
            <!-- 管理员强制关闭违规订单，需写明原因 -->
            <el-button
              v-if="isAdmin && row.status === 1"
              text
              type="danger"
              size="small"
              @click="openForceClose(row)"
            >
              强制关闭
            </el-button>
            <!-- 纠纷只有管理员能处理，学生只能看结论 -->
            <el-button
              v-if="isAdmin"
              text
              :type="row.disputeStatus === DISPUTE_STATUS.PROCESSING ? 'warning' : 'info'"
              size="small"
              @click="openDispute(row)"
            >
              {{ row.disputeStatus === DISPUTE_STATUS.PROCESSING ? '处理纠纷' : '介入' }}
            </el-button>
            <el-button
              v-if="row.status === 3 || row.status === 4"
              text
              type="danger"
              size="small"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="order-list__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>

    <!-- 订单详情弹窗 -->
    <el-dialog v-model="detailVisible" title="订单详情" width="600px">
      <template v-if="currentOrder">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ currentOrder.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态"><OrderStatusTag :status="currentOrder.status" /></el-descriptions-item>
          <el-descriptions-item label="联系方式">{{ currentOrder.contact }}</el-descriptions-item>
          <el-descriptions-item label="支付方式">
            {{ PAY_METHOD_LABELS[currentOrder.payMethod] || '未支付' }}
          </el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ formatTime(currentOrder.payTime) || '未支付' }}</el-descriptions-item>
          <el-descriptions-item label="下单时间" :span="2">{{ formatTime(currentOrder.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ currentOrder.remark || '无' }}</el-descriptions-item>
          <el-descriptions-item label="资金结算">
            <el-tag
              :type="currentOrder.settleStatus ? 'success' : 'warning'"
              size="small"
              effect="plain"
            >
              {{ currentOrder.settleStatus ? '已放款给卖家' : '平台托管中' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="放款时间">
            {{ formatTime(currentOrder.settleTime) || '未放款' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.settleNote" label="放款备注" :span="2">
            {{ currentOrder.settleNote }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.disputeStatus" label="纠纷状态">
            <el-tag :type="DISPUTE_TAG_TYPES[currentOrder.disputeStatus]" size="small" effect="plain">
              {{ DISPUTE_LABELS[currentOrder.disputeStatus] }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.disputeStatus" label="平台处理说明">
            {{ currentOrder.disputeNote || '处理中，尚未给出结论' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.refundStatus" label="退款">
            <el-tag :type="REFUND_TAG_TYPES[currentOrder.refundStatus]" size="small" effect="plain">
              {{ REFUND_LABELS[currentOrder.refundStatus] }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.refundStatus" label="退款类型">
            {{ REFUND_TYPE_LABELS[currentOrder.refundType] || '—' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.refundStatus" label="退款原因" :span="2">
            {{ currentOrder.refundReason }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.refundNote" label="退款处理说明" :span="2">
            {{ currentOrder.refundNote }}
          </el-descriptions-item>
          <el-descriptions-item v-if="currentOrder.closeNote" label="平台关闭原因" :span="2">
            {{ currentOrder.closeNote }}
          </el-descriptions-item>
        </el-descriptions>

        <h4 style="margin: 16px 0 8px">闲置明细</h4>
        <div v-for="item in currentOrder.items" :key="item.id" class="order-list__detail-item">
          <img :src="item.productImage || placeholderImg" class="order-list__detail-img" />
          <span class="order-list__detail-name">{{ item.productName }}</span>
          <PriceTag :price="item.price" />
        </div>

        <div class="order-list__detail-total">
          订单总额：<PriceTag :price="currentOrder.totalAmount" size="lg" />
        </div>
      </template>
    </el-dialog>
    <!-- 确认交付 -->
    <el-dialog v-model="shipVisible" title="确认交付" width="420px">
      <p class="order-list__ship-tip">
        确认后订单进入「已交付」，等买家确认收到即可完成。款项仍由平台托管。
      </p>
      <el-alert
        v-if="shipTarget && shipTarget.status === 5"
        class="order-list__ship-tip"
        type="warning"
        :closable="false"
        show-icon
        title="买家已申请取消。确认交付即视为已当面交货、拒绝取消，交易继续。"
      />
      <template #footer>
        <el-button @click="shipVisible = false">取消</el-button>
        <el-button type="primary" :loading="shipSubmitting" @click="submitShip">确认交付</el-button>
      </template>
    </el-dialog>

    <!-- 管理员强制关闭违规订单 -->
    <el-dialog v-model="forceCloseVisible" title="强制关闭订单" width="460px">
      <template v-if="forceCloseTarget">
        <el-alert
          class="order-list__settle-alert"
          type="warning"
          :closable="false"
          show-icon
          title="强制关闭后订单作废、闲置重新上架，且不可撤销"
        />
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ forceCloseTarget.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="订单金额">
            <PriceTag :price="forceCloseTarget.totalAmount" />
          </el-descriptions-item>
        </el-descriptions>
        <el-form ref="forceCloseFormRef" :model="forceCloseForm" :rules="forceCloseRules" label-width="80px" style="margin-top: 16px">
          <el-form-item label="关闭原因" prop="reason">
            <el-input
              v-model="forceCloseForm.reason"
              type="textarea"
              :rows="3"
              maxlength="255"
              show-word-limit
              placeholder="写清违规原因，买卖双方在订单详情里都能看到"
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="forceCloseVisible = false">取消</el-button>
        <el-button type="primary" :loading="forceCloseSubmitting" @click="submitForceClose">确认关闭</el-button>
      </template>
    </el-dialog>

    <!-- 放款给卖家 -->
    <el-dialog v-model="settleVisible" title="放款给卖家" width="460px">
      <template v-if="settleTarget">
        <el-alert
          class="order-list__settle-alert"
          type="warning"
          :closable="false"
          show-icon
          title="放款后不可撤销"
        />
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ settleTarget.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="放款金额">
            <PriceTag :price="settleTarget.totalAmount" />
          </el-descriptions-item>
          <el-descriptions-item label="买家确认时间">
            {{ formatTime(settleTarget.updatedAt) }}
          </el-descriptions-item>
        </el-descriptions>
        <el-form label-width="80px" style="margin-top: 16px">
          <el-form-item label="放款备注">
            <el-input
              v-model="settleNote"
              type="textarea"
              :rows="3"
              maxlength="255"
              show-word-limit
              placeholder="可选，比如转账流水号，买卖双方在订单详情里能看到"
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="settleVisible = false">取消</el-button>
        <el-button type="primary" :loading="settleSubmitting" @click="submitSettle">
          确认放款
        </el-button>
      </template>
    </el-dialog>

    <!-- 平台介入纠纷 -->
    <el-dialog v-model="disputeVisible" title="平台介入纠纷" width="460px">
      <el-form ref="disputeFormRef" :model="disputeForm" :rules="disputeRules" label-width="90px">
        <el-form-item label="订单号">
          <span>{{ disputeTarget?.orderNo }}</span>
        </el-form-item>
        <el-form-item label="处理状态" prop="disputeStatus">
          <el-radio-group v-model="disputeForm.disputeStatus">
            <el-radio :value="DISPUTE_STATUS.PROCESSING">介入中</el-radio>
            <el-radio :value="DISPUTE_STATUS.RESOLVED">已处理</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="处理说明" prop="disputeNote">
          <el-input
            v-model="disputeForm.disputeNote"
            type="textarea"
            :rows="4"
            maxlength="300"
            show-word-limit
            placeholder="写清处理结果，买卖双方在订单详情里都能看到"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="disputeVisible = false">取消</el-button>
        <el-button type="primary" :loading="disputeSubmitting" @click="submitDispute">提交</el-button>
      </template>
    </el-dialog>

    <!-- 处理买家退款申请 -->
    <el-dialog v-model="refundVisible" title="处理退款申请" width="480px">
      <template v-if="refundTarget">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="订单号">{{ refundTarget.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="订单金额">
            <PriceTag :price="refundTarget.totalAmount" />
          </el-descriptions-item>
          <el-descriptions-item label="退款类型">
            {{ REFUND_TYPE_LABELS[refundTarget.refundType] || '—' }}
          </el-descriptions-item>
          <el-descriptions-item label="买家原因">{{ refundTarget.refundReason }}</el-descriptions-item>
        </el-descriptions>

        <el-form ref="refundFormRef" :model="refundForm" :rules="refundRules" label-width="90px" style="margin-top: 16px">
          <el-form-item label="处理结果" prop="refundStatus">
            <el-radio-group v-model="refundForm.refundStatus">
              <el-radio :value="REFUND_STATUS.REFUNDED">同意退款</el-radio>
              <el-radio :value="REFUND_STATUS.REJECTED">拒绝</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="处理说明" prop="note">
            <el-input
              v-model="refundForm.note"
              type="textarea"
              :rows="3"
              maxlength="255"
              show-word-limit
              placeholder="拒绝时必须写清原因，买家能看到"
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="refundVisible = false">取消</el-button>
        <el-button type="primary" :loading="refundSubmitting" @click="submitRefund">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getAdminOrders, getAdminOrderDetail, adminDeleteOrder,
  shipOrder, agreeCancelOrder, setOrderDispute, handleOrderRefund, settleOrder, forceCloseOrder
} from '@/api/order-admin'
import {
  ORDER_STATUS_MAP, DISPUTE_STATUS, DISPUTE_LABELS, DISPUTE_TAG_TYPES, ROLES,
  REFUND_STATUS, REFUND_LABELS, REFUND_TAG_TYPES, REFUND_TYPE_LABELS, PAY_METHOD_LABELS,
  SETTLE_STATUS
} from '@/utils/constants'
import { useUserStore } from '@/stores/user'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'
import OrderStatusTag from '@/components/OrderStatusTag.vue'
import PriceTag from '@/components/PriceTag.vue'

const userStore = useUserStore()
// 纠纷介入是管理员的职责，学生只能看结论
const isAdmin = computed(() => userStore.user?.role === ROLES.ADMIN)

const loading = ref(false)
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const statusFilter = ref(null)
const settleFilter = ref(null)
const orderNoKeyword = ref('')
const detailVisible = ref(false)
const currentOrder = ref(null)

// 确认交付（卖家线下把闲置交给买家）
const shipVisible = ref(false)
const shipSubmitting = ref(false)
const shipTarget = ref(null)

// 放款（买家确认收到后，平台把钱结算给卖家）
const settleVisible = ref(false)
const settleSubmitting = ref(false)
const settleTarget = ref(null)
const settleNote = ref('')

// 管理员强制关闭违规订单
const forceCloseVisible = ref(false)
const forceCloseSubmitting = ref(false)
const forceCloseFormRef = ref(null)
const forceCloseTarget = ref(null)
const forceCloseForm = ref({ reason: '' })
// 关闭原因必须写清楚，买卖双方才知道这单为什么被平台关掉
const forceCloseRules = {
  reason: [{ required: true, message: '请填写强制关闭原因', trigger: 'blur' }]
}

// 纠纷处理
const disputeVisible = ref(false)
const disputeSubmitting = ref(false)
const disputeFormRef = ref(null)
const disputeTarget = ref(null)
const disputeForm = ref({ disputeStatus: DISPUTE_STATUS.PROCESSING, disputeNote: '' })

// 结论必须写清楚，不然买卖双方看不到为什么这么判；介入中可以先不写
const disputeRules = {
  disputeNote: [
    {
      validator: (rule, value, callback) => {
        if (disputeForm.value.disputeStatus === DISPUTE_STATUS.RESOLVED && !value?.trim()) {
          callback(new Error('标记为「已处理」时必须填写处理说明'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" fill="%23f0f0f0"><rect width="40" height="40"/></svg>'
)

// 处理退款申请
const refundVisible = ref(false)
const refundSubmitting = ref(false)
const refundFormRef = ref(null)
const refundTarget = ref(null)
const refundForm = ref({ refundStatus: REFUND_STATUS.REFUNDED, note: '' })

// 拒绝一定要写原因，买家才知道为什么没退成
const refundRules = {
  note: [
    {
      validator: (rule, value, callback) => {
        if (refundForm.value.refundStatus === REFUND_STATUS.REJECTED && !value?.trim()) {
          callback(new Error('拒绝退款时必须填写处理说明'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

function formatTime(time) {
  return time ? time.replace('T', ' ').substring(0, 19) : ''
}

async function fetchOrders() {
  loading.value = true
  try {
    const data = await getAdminOrders({
      status: statusFilter.value,
      settleScope: settleFilter.value,
      orderNo: orderNoKeyword.value,
      page: page.value,
      size: size.value
    })
    orders.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleFilter() {
  page.value = 1
  fetchOrders()
}

function handlePageChange(p) {
  page.value = p
  fetchOrders()
}

async function viewDetail(row) {
  currentOrder.value = await getAdminOrderDetail(row.id)
  detailVisible.value = true
}

function handleShip(row) {
  shipTarget.value = row
  shipVisible.value = true
}

async function submitShip() {
  shipSubmitting.value = true
  try {
    await shipOrder(shipTarget.value.id)
    ElMessage.success('已确认交付')
    shipVisible.value = false
    fetchOrders()
  } finally {
    shipSubmitting.value = false
  }
}

async function handleAgreeCancel(row) {
  await ElMessageBox.confirm(
    '确定同意买家的取消申请？同意后订单作废、款项退回买家、闲置重新上架。',
    '同意取消'
  )
  await agreeCancelOrder(row.id)
  ElMessage.success('已同意取消')
  fetchOrders()
}

function openForceClose(row) {
  forceCloseTarget.value = row
  forceCloseForm.value = { reason: '' }
  forceCloseVisible.value = true
}

async function submitForceClose() {
  const valid = await forceCloseFormRef.value.validate().catch(() => false)
  if (!valid) return

  forceCloseSubmitting.value = true
  try {
    await forceCloseOrder(forceCloseTarget.value.id, { reason: forceCloseForm.value.reason.trim() })
    ElMessage.success('已强制关闭')
    forceCloseVisible.value = false
    fetchOrders()
  } finally {
    forceCloseSubmitting.value = false
  }
}

function openSettle(row) {
  settleTarget.value = row
  settleNote.value = ''
  settleVisible.value = true
}

async function submitSettle() {
  settleSubmitting.value = true
  try {
    await settleOrder(settleTarget.value.id, { note: settleNote.value.trim() })
    ElMessage.success('已放款给卖家')
    settleVisible.value = false
    fetchOrders()
  } finally {
    settleSubmitting.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm('确定删除该订单？删除后不可恢复。', '提示')
  await adminDeleteOrder(row.id)
  ElMessage.success('已删除')
  fetchOrders()
}

function openDispute(row) {
  disputeTarget.value = row
  // 已经介入中的，回填原来的说明，方便管理员补充结论
  disputeForm.value = {
    disputeStatus: DISPUTE_STATUS.PROCESSING,
    disputeNote: row.disputeNote || ''
  }
  disputeVisible.value = true
}

async function submitDispute() {
  const valid = await disputeFormRef.value.validate().catch(() => false)
  if (!valid) return

  disputeSubmitting.value = true
  try {
    await setOrderDispute(disputeTarget.value.id, {
      disputeStatus: disputeForm.value.disputeStatus,
      note: disputeForm.value.disputeNote
    })
    ElMessage.success(disputeForm.value.disputeStatus === DISPUTE_STATUS.RESOLVED ? '已完成处理' : '已标记介入')
    disputeVisible.value = false
    fetchOrders()
  } finally {
    disputeSubmitting.value = false
  }
}

onMounted(fetchOrders)

function openRefund(row) {
  refundTarget.value = row
  refundForm.value = { refundStatus: REFUND_STATUS.REFUNDED, note: '' }
  refundVisible.value = true
}

async function submitRefund() {
  const valid = await refundFormRef.value.validate().catch(() => false)
  if (!valid) return

  refundSubmitting.value = true
  try {
    await handleOrderRefund(refundTarget.value.id, {
      refundStatus: refundForm.value.refundStatus,
      note: refundForm.value.note
    })
    ElMessage.success(
      refundForm.value.refundStatus === REFUND_STATUS.REFUNDED ? '已同意退款' : '已拒绝退款'
    )
    refundVisible.value = false
    fetchOrders()
  } finally {
    refundSubmitting.value = false
  }
}
</script>

<style scoped>
.order-list__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-6);
}
.order-list__filters {
  display: flex;
  gap: var(--spacing-3);
}
.order-list__muted {
  color: var(--color-text-placeholder);
}
.order-list__ship-tip {
  margin: 0;
  line-height: 1.6;
  color: var(--color-text-regular);
}
.order-list__settle-alert {
  margin-bottom: 16px;
  border-radius: 10px;
}
.order-list__pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--spacing-4);
}
.order-list__detail-item {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  padding: var(--spacing-2) 0;
}
.order-list__detail-item + .order-list__detail-item {
  border-top: var(--border-light);
}
.order-list__detail-img {
  width: 40px;
  height: 40px;
  object-fit: cover;
  border-radius: var(--radius-sm);
}
.order-list__detail-name {
  flex: 1;
}
.order-list__detail-total {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: var(--spacing-2);
  margin-top: var(--spacing-4);
  padding-top: var(--spacing-4);
  border-top: var(--border-light);
}

/* 标题已由布局面包屑承担，这里的 h2 只作区块名 */
.order-list h2 {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
}
</style>
