<template>
  <div class="product-audit">
    <div class="product-audit__header">
      <h2>闲置审核</h2>
      <div class="product-audit__actions">
        <SearchBar v-model="keyword" placeholder="搜索闲置名称" @search="handleSearch" />
        <el-button :icon="Refresh" @click="fetchProducts">刷新</el-button>
      </div>
    </div>

    <!-- 默认看全部：发布即通过，待审队列里通常只有整改重提的闲置 -->
    <el-radio-group v-model="activeAudit" class="product-audit__tabs" @change="handleSearch">
      <el-radio-button :value="ALL_AUDIT">全部</el-radio-button>
      <el-radio-button :value="AUDIT_STATUS.PENDING">待审核</el-radio-button>
      <el-radio-button :value="AUDIT_STATUS.APPROVED">已通过</el-radio-button>
      <el-radio-button :value="AUDIT_STATUS.REJECTED">已驳回</el-radio-button>
    </el-radio-group>

    <el-card>
      <el-table v-loading="loading" :data="products" stripe>
        <el-table-column label="闲置" min-width="220">
          <template #default="{ row }">
            <div class="product-audit__cell">
              <img :src="row.image || placeholderImg" class="product-audit__img" />
              <div class="product-audit__stack">
                <span>{{ row.name }}</span>
                <span class="product-audit__desc">{{ row.description || '没有填写描述' }}</span>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="发布者" min-width="140">
          <template #default="{ row }">
            <div class="product-audit__stack">
              <span>{{ row.sellerName || '—' }}</span>
              <span class="product-audit__desc">{{ row.sellerPhone || '—' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="价格" width="100">
          <template #default="{ row }">
            <PriceTag :price="row.price" />
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类别" width="90" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.stock === 1 ? 'success' : 'info'" size="small" effect="plain">
              {{ row.stock === 1 ? '在售' : '已售出' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="审核状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="AUDIT_TAG_TYPES[row.auditStatus] || 'info'" size="small" effect="light">
              {{ PRODUCT_AUDIT_LABELS[row.auditStatus] || '已通过' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right" align="center">
          <template #default="{ row }">
            <div class="product-audit__ops">
              <!-- 已通过的不再给「通过」，驳回保留：发现新的违规也能重新驳回并补原因 -->
              <el-button
                v-if="auditStatusOf(row) !== AUDIT_STATUS.APPROVED"
                text
                type="success"
                size="small"
                @click="handleAudit(row, AUDIT_STATUS.APPROVED)"
              >
                通过
              </el-button>
              <el-button text type="danger" size="small" @click="openReject(row)">驳回</el-button>
              <el-divider direction="vertical" />
              <el-button text type="primary" size="small" @click="openPreview(row)">查看</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="product-audit__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>

    <!-- 驳回：原因必填，学生在闲置管理里能看到 -->
    <el-dialog v-model="rejectVisible" title="驳回闲置" width="480px">
      <p class="product-audit__reject-target">
        即将驳回：<strong>{{ rejectTarget.name }}</strong>
      </p>
      <el-form ref="rejectFormRef" :model="rejectForm" :rules="rejectRules" label-width="80px">
        <el-form-item label="驳回原因" prop="remark">
          <el-input
            v-model="rejectForm.remark"
            type="textarea"
            :rows="3"
            maxlength="255"
            show-word-limit
            placeholder="例如：描述里含有违规词，请修改后重新提交"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="rejecting" @click="submitReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <!-- 查看：管理员要看清闲置本身才能判断，不跳去买家页（待审的买家页也看不到） -->
    <el-dialog v-model="previewVisible" title="闲置详情" width="520px">
      <div class="product-audit__preview">
        <img :src="preview.image || placeholderImg" class="product-audit__preview-img" />
        <el-descriptions :column="1" border>
          <el-descriptions-item label="闲置名称">{{ preview.name }}</el-descriptions-item>
          <el-descriptions-item label="发布者">
            {{ preview.sellerName || '—' }}（{{ preview.sellerPhone || '—' }}）
          </el-descriptions-item>
          <el-descriptions-item label="价格 / 入手价">
            ¥ {{ Number(preview.price || 0).toFixed(2) }}
            <span class="product-audit__muted">
              / {{ preview.originalPrice ? '¥ ' + Number(preview.originalPrice).toFixed(2) : '未填' }}
            </span>
          </el-descriptions-item>
          <el-descriptions-item label="成色 / 议价">
            {{ CONDITION_LABELS[preview.productCondition] || '未填' }} /
            {{ CAN_BARGAIN_LABELS[preview.canBargain] || '未填' }}
          </el-descriptions-item>
          <el-descriptions-item label="类别 / 状态">
            {{ preview.category || '—' }} / {{ preview.stock === 1 ? '在售' : '已售出' }}
          </el-descriptions-item>
          <el-descriptions-item label="交易地点">{{ preview.tradePlace || '未填' }}</el-descriptions-item>
          <el-descriptions-item label="闲置描述">
            {{ preview.description || '（没有填写描述）' }}
          </el-descriptions-item>
          <el-descriptions-item v-if="preview.auditRemark" label="上次驳回原因">
            {{ preview.auditRemark }}
          </el-descriptions-item>
        </el-descriptions>
      </div>

      <template #footer>
        <el-button @click="previewVisible = false">关闭</el-button>
        <el-button type="danger" plain @click="rejectFromPreview">驳回</el-button>
        <el-button
          v-if="auditStatusOf(preview) !== AUDIT_STATUS.APPROVED"
          type="success"
          @click="approveFromPreview"
        >
          通过
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getManageProducts, getManageProduct, auditProduct } from '@/api/product-admin'
import {
  AUDIT_STATUS,
  AUDIT_TAG_TYPES,
  PRODUCT_AUDIT_LABELS,
  CONDITION_LABELS,
  CAN_BARGAIN_LABELS
} from '@/utils/constants'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'
import PriceTag from '@/components/PriceTag.vue'

/** 「全部」只是个占位值，发请求时翻成 undefined，别把 -1 塞给后端 */
const ALL_AUDIT = -1

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const products = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
// 待办入口会带 auditStatus 参数直接落到对应筛选，其余情况默认看全部
const activeAudit = ref(toAuditFilter(route.query.auditStatus))

function toAuditFilter(value) {
  const n = Number(value)
  return [AUDIT_STATUS.PENDING, AUDIT_STATUS.APPROVED, AUDIT_STATUS.REJECTED].includes(n) ? n : ALL_AUDIT
}

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" fill="%23f0f0f0"><rect width="40" height="40"/></svg>'
)

const rejectVisible = ref(false)
const rejecting = ref(false)
const rejectFormRef = ref(null)
const rejectForm = ref({ remark: '' })
const rejectTarget = ref({})

const previewVisible = ref(false)
const preview = ref({})

const rejectRules = {
  remark: [
    { required: true, message: '请填写驳回原因，学生得知道改什么', trigger: 'blur' },
    { max: 255, message: '最多 255 个字符', trigger: 'blur' }
  ]
}

async function fetchProducts() {
  loading.value = true
  try {
    const data = await getManageProducts({
      keyword: keyword.value || undefined,
      auditStatus: activeAudit.value === ALL_AUDIT ? undefined : activeAudit.value,
      page: page.value,
      size: size.value
    })
    products.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchProducts()
}

function handlePageChange(p) {
  page.value = p
  fetchProducts()
}

async function handleAudit(row, auditStatus) {
  if (auditStatus === AUDIT_STATUS.APPROVED) {
    try {
      await ElMessageBox.confirm(
        `通过「${row.name}」？通过后其他同学就能看到并下单了。`,
        '审核通过',
        { confirmButtonText: '通过', cancelButtonText: '取消', type: 'info' }
      )
    } catch {
      return
    }
  }
  await auditProduct(row.id, { auditStatus })
  ElMessage.success('已通过')
  fetchProducts()
}

function openReject(row) {
  rejectTarget.value = row
  rejectForm.value = { remark: '' }
  rejectVisible.value = true
}

async function submitReject() {
  const valid = await rejectFormRef.value.validate().catch(() => false)
  if (!valid) return

  rejecting.value = true
  try {
    await auditProduct(rejectTarget.value.id, {
      auditStatus: AUDIT_STATUS.REJECTED,
      remark: rejectForm.value.remark
    })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    fetchProducts()
  } finally {
    rejecting.value = false
  }
}

function openPreview(row) {
  preview.value = row
  previewVisible.value = true
}

/** 老数据可能没有审核结果，按「已通过」处理，与列表标签的默认显示保持一致 */
function auditStatusOf(row) {
  return row.auditStatus == null ? AUDIT_STATUS.APPROVED : row.auditStatus
}

async function approveFromPreview() {
  const target = preview.value
  previewVisible.value = false
  await handleAudit(target, AUDIT_STATUS.APPROVED)
}

function rejectFromPreview() {
  const target = preview.value
  previewVisible.value = false
  openReject(target)
}

/** 从闲置管理点「审核」进来时带着 productId，把这件单独拉出来直接看 */
async function openFromQuery() {
  const id = Number(route.query.productId)
  if (!id) return
  // 清掉参数，免得刷新页面又弹一次
  const query = { ...route.query }
  delete query.productId
  router.replace({ path: route.path, query })
  try {
    preview.value = await getManageProduct(id)
    previewVisible.value = true
  } catch {
    ElMessage.warning('这件闲置已经不存在了')
  }
}

onMounted(() => {
  fetchProducts()
  openFromQuery()
})
</script>

<style scoped>
.product-audit__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--spacing-3);
  margin-bottom: var(--spacing-3);
}
.product-audit__actions {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  flex-wrap: wrap;
}
.product-audit__tabs {
  margin-bottom: var(--spacing-4);
}
.product-audit__cell {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
}
.product-audit__img {
  width: 44px;
  height: 44px;
  object-fit: cover;
  border-radius: var(--radius-base);
  flex-shrink: 0;
}
.product-audit__stack {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.product-audit__desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
/* 操作列：一行放得下，别让按钮换行把行高撑成两截 */
.product-audit__ops {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}
.product-audit__ops :deep(.el-button) {
  margin-left: 0;
  padding: 0 6px;
}
.product-audit__ops :deep(.el-divider--vertical) {
  margin: 0 2px;
}
.product-audit__pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--spacing-4);
}
.product-audit__reject-target {
  margin: 0 0 var(--spacing-4);
}
.product-audit__preview-img {
  width: 100%;
  max-height: 220px;
  object-fit: contain;
  border-radius: var(--radius-base);
  margin-bottom: var(--spacing-4);
  background: var(--color-bg-body);
}
.product-audit__muted {
  color: var(--color-text-secondary);
}

/* 标题已由布局面包屑承担，这里的 h2 只作区块名 */
.product-audit h2 {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
}
</style>
