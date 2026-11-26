<template>
  <div class="product-list">
    <div class="product-list__header">
      <h2>闲置管理</h2>
      <div class="product-list__actions">
        <el-select
          v-if="isAdmin"
          v-model="auditFilter"
          class="product-list__filter"
          @change="handleSearch"
        >
          <el-option label="全部审核状态" :value="ALL_AUDIT" />
          <el-option label="待审核" :value="AUDIT_STATUS.PENDING" />
          <el-option label="已通过" :value="AUDIT_STATUS.APPROVED" />
          <el-option label="已驳回" :value="AUDIT_STATUS.REJECTED" />
        </el-select>
        <SearchBar v-model="keyword" placeholder="搜索闲置名称" @search="handleSearch" />
        <el-button v-if="isStudent" type="primary" :icon="Plus" @click="$router.push('/admin/product')">
          发布闲置
        </el-button>
      </div>
    </div>

    <el-card>
      <el-table v-loading="loading" :data="products" stripe>
        <el-table-column label="闲置" min-width="200">
          <template #default="{ row }">
            <div class="product-list__cell">
              <img :src="row.image || placeholderImg" class="product-list__img" />
              <span>{{ row.name }}</span>
            </div>
          </template>
        </el-table-column>

        <!-- 管理员看全平台闲置，得知道是谁挂出来的 -->
        <el-table-column v-if="isAdmin" label="发布者" min-width="130">
          <template #default="{ row }">
            <div class="product-list__stack">
              <span>{{ row.sellerName || '—' }}</span>
              <span class="product-list__desc">{{ row.sellerPhone || '—' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="price" label="价格" width="100">
          <template #default="{ row }">
            <PriceTag :price="row.price" />
          </template>
        </el-table-column>
        <el-table-column prop="category" label="类别" width="90" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.stock === 1 ? 'success' : 'info'" size="small">
              {{ row.stock === 1 ? '在售' : '已售出' }}
            </el-tag>
          </template>
        </el-table-column>

        <!-- 审核状态：待审核的商品前台看不到，管理员得去「商品审核」里处理 -->
        <el-table-column label="审核" width="92">
          <template #default="{ row }">
            <el-popover
              v-if="row.auditStatus === AUDIT_STATUS.REJECTED && row.auditRemark"
              placement="top"
              :width="260"
              trigger="hover"
            >
              <template #reference>
                <el-tag type="danger" size="small" effect="light">已驳回</el-tag>
              </template>
              <div class="product-list__remark">
                <p class="product-list__remark-title">驳回原因</p>
                <p>{{ row.auditRemark }}</p>
              </div>
            </el-popover>
            <el-tag
              v-else
              :type="AUDIT_TAG_TYPES[row.auditStatus] || 'info'"
              size="small"
              effect="light"
            >
              {{ PRODUCT_AUDIT_LABELS[row.auditStatus] || '已通过' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="操作" :width="isAdmin ? 88 : 158" fixed="right" align="center">
          <template #default="{ row }">
            <div class="product-list__ops">
              <!-- 管理员不碰上下架和删除：闲置的可见性归发布者，违规处理统一走审核页的驳回 -->
              <el-button
                v-if="isAdmin"
                text
                type="primary"
                size="small"
                @click="goAudit(row)"
              >
                审核
              </el-button>
              <template v-else>
                <!-- 已售出的闲置加了后端校验，这里同步禁用，别让人白点一次 -->
                <el-tooltip v-if="row.stock !== 1" content="已售出，不能再修改" placement="top">
                  <span>
                    <el-button text type="primary" size="small" disabled>编辑</el-button>
                  </span>
                </el-tooltip>
                <el-button
                  v-else
                  text
                  type="primary"
                  size="small"
                  @click="$router.push(`/admin/product/${row.id}`)"
                >
                  编辑
                </el-button>
                <!-- 已售出的闲置库存回不来，重新上架只会让买家点进来发现买不了；
                     但还是允许把已上架的旧数据撤下来 -->
                <el-tooltip
                  v-if="row.stock !== 1 && row.status !== 1"
                  content="已售出，无法重新上架"
                  placement="top"
                >
                  <span>
                    <el-button text type="success" size="small" disabled>上架</el-button>
                  </span>
                </el-tooltip>
                <el-button
                  v-else
                  text
                  :type="row.status === 1 ? 'warning' : 'success'"
                  size="small"
                  @click="handleToggleStatus(row)"
                >
                  {{ row.status === 1 ? '下架' : '上架' }}
                </el-button>
                <el-popconfirm title="确定删除该闲置？" @confirm="handleDelete(row.id)">
                  <template #reference>
                    <el-button text type="danger" size="small">删除</el-button>
                  </template>
                </el-popconfirm>
              </template>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="product-list__pagination">
        <Pagination :page="page" :size="size" :total="total" @change="handlePageChange" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { getManageProducts, updateProductStatus, deleteProduct } from '@/api/product-admin'
import { useUserStore } from '@/stores/user'
import { ROLES, AUDIT_STATUS, AUDIT_TAG_TYPES, PRODUCT_AUDIT_LABELS } from '@/utils/constants'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'
import PriceTag from '@/components/PriceTag.vue'

/** 「全部」只是个占位值，发请求时翻成 undefined */
const ALL_AUDIT = -1

const router = useRouter()
const userStore = useUserStore()
const loading = ref(false)
const products = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const keyword = ref('')
const auditFilter = ref(ALL_AUDIT)

// 发布闲置是学生的事，管理员只做管理
const isStudent = computed(() => userStore.user?.role === ROLES.USER)
const isAdmin = computed(() => userStore.user?.role === ROLES.ADMIN)

const placeholderImg = 'data:image/svg+xml,' + encodeURIComponent(
  '<svg xmlns="http://www.w3.org/2000/svg" width="40" height="40" fill="%23f0f0f0"><rect width="40" height="40"/></svg>'
)

async function fetchProducts() {
  loading.value = true
  try {
    const data = await getManageProducts({
      keyword: keyword.value,
      auditStatus: isAdmin.value && auditFilter.value !== ALL_AUDIT ? auditFilter.value : undefined,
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

async function handleToggleStatus(row) {
  const newStatus = row.status === 1 ? 0 : 1
  await updateProductStatus(row.id, { status: newStatus })
  ElMessage.success(newStatus === 1 ? '已上架' : '已下架')
  fetchProducts()
}

async function handleDelete(id) {
  await deleteProduct(id)
  ElMessage.success('已删除')
  fetchProducts()
}

/** 带上闲置编号进审核页，那边会把这一件直接拉出来 */
function goAudit(row) {
  router.push({ path: '/admin/product-audit', query: { productId: row.id } })
}

onMounted(fetchProducts)
</script>

<style scoped>
.product-list__header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--spacing-6);
}
.product-list__actions {
  display: flex;
  gap: var(--spacing-3);
}
.product-list__filter {
  width: 140px;
}
.product-list__cell {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
}
.product-list__img {
  width: 40px;
  height: 40px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.product-list__stack {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.product-list__desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.product-list__remark p {
  margin: 0;
  line-height: 1.5;
  word-break: break-word;
}
.product-list__remark-title {
  font-weight: var(--font-weight-medium);
  margin-bottom: 4px !important;
}
/* 操作列：一行放得下，别让按钮换行把行高撑成两截 */
.product-list__ops {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}
.product-list__ops :deep(.el-button) {
  margin-left: 0;
  padding: 0 6px;
}
.product-list__pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: var(--spacing-4);
}

/* 标题已由布局面包屑承担，这里的 h2 只作区块名 */
.product-list h2 {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-primary);
}
</style>
