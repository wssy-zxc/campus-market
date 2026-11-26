<template>
  <div class="dashboard">
    <!-- 平台整体概览：只有管理员看得到，待办项点一下就跳过去处理 -->
    <template v-if="isAdminView">
      <h3 class="dashboard__group-title">平台概览</h3>
      <div v-loading="loadingOverview" class="dashboard__cards">
        <el-card shadow="hover" class="dashboard__card">
          <div class="dashboard__card-value">{{ overview.totalUserCount ?? 0 }}</div>
          <div class="dashboard__card-label">总用户数</div>
        </el-card>
        <el-card shadow="hover" class="dashboard__card">
          <div class="dashboard__card-value">{{ overview.totalPublisherCount ?? 0 }}</div>
          <div class="dashboard__card-label">发布者数</div>
        </el-card>
        <el-card shadow="hover" class="dashboard__card">
          <div class="dashboard__card-value dashboard__card-value--success">
            ¥{{ money(overview.totalSalesAmount) }}
          </div>
          <div class="dashboard__card-label">累计成交额</div>
        </el-card>
        <el-card shadow="hover" class="dashboard__card">
          <div class="dashboard__card-value">{{ overview.totalProductCount }}</div>
          <div class="dashboard__card-label">闲置总数</div>
        </el-card>
      </div>

      <h3 class="dashboard__group-title">待办事项</h3>
      <div v-loading="loadingOverview" class="dashboard__cards">
        <el-card
          shadow="hover"
          class="dashboard__card is-clickable"
          @click="$router.push({ path: '/admin/product-audit', query: { auditStatus: AUDIT_STATUS.PENDING } })"
        >
          <div class="dashboard__card-value dashboard__card-value--warning">
            {{ overview.pendingProductAudit ?? 0 }}
          </div>
          <div class="dashboard__card-label">待审闲置</div>
        </el-card>
        <el-card
          shadow="hover"
          class="dashboard__card is-clickable"
          @click="$router.push('/admin/orders')"
        >
          <div class="dashboard__card-value dashboard__card-value--danger">
            {{ overview.pendingDisputeCount ?? 0 }}
          </div>
          <div class="dashboard__card-label">纠纷介入中</div>
        </el-card>
        <el-card
          shadow="hover"
          class="dashboard__card is-clickable"
          @click="$router.push('/admin/orders')"
        >
          <div class="dashboard__card-value dashboard__card-value--warning">
            {{ overview.pendingRefundCount ?? 0 }}
          </div>
          <div class="dashboard__card-label">待处理退款</div>
        </el-card>
        <!-- 托管中的钱：点进去就是订单管理，筛一下就能逐笔放款 -->
        <el-card
          shadow="hover"
          class="dashboard__card is-clickable"
          @click="$router.push('/admin/orders')"
        >
          <div class="dashboard__card-value dashboard__card-value--danger">
            {{ overview.pendingSettleCount ?? 0 }}
          </div>
          <div class="dashboard__card-label">待放款</div>
        </el-card>
      </div>
      <div v-loading="loadingOverview" class="dashboard__cards">
        <el-card
          shadow="hover"
          class="dashboard__card is-clickable"
          @click="$router.push('/admin/orders')"
        >
          <div class="dashboard__card-value dashboard__card-value--warning">
            ¥{{ money(overview.escrowAmount) }}
          </div>
          <div class="dashboard__card-label">平台托管中</div>
        </el-card>
      </div>
    </template>

    <!-- 经营概览：学生看自己发布的闲置，管理员看全平台 -->
    <h3 class="dashboard__group-title">{{ isAdminView ? '今日经营' : '我的数据' }}</h3>
    <div v-loading="loadingOverview" class="dashboard__cards">
      <el-card shadow="hover" class="dashboard__card">
        <div class="dashboard__card-value">{{ overview.todayOrderCount }}</div>
        <div class="dashboard__card-label">今日订单</div>
      </el-card>
      <el-card shadow="hover" class="dashboard__card">
        <div class="dashboard__card-value dashboard__card-value--success">¥{{ money(overview.todaySalesAmount) }}</div>
        <div class="dashboard__card-label">今日销售额</div>
      </el-card>
      <el-card shadow="hover" class="dashboard__card">
        <div class="dashboard__card-value dashboard__card-value--warning">{{ overview.pendingOrderCount }}</div>
        <div class="dashboard__card-label">待交付订单</div>
      </el-card>
      <!-- 卖家最关心的一栏：钱还在平台、还没结算到自己账上 -->
      <el-card
        shadow="hover"
        class="dashboard__card is-clickable"
        @click="$router.push('/admin/orders')"
      >
        <div class="dashboard__card-value dashboard__card-value--success">
          ¥{{ money(overview.escrowAmount) }}
        </div>
        <div class="dashboard__card-label">待结算金额</div>
      </el-card>
    </div>

    <!-- 图表区 -->
    <div class="dashboard__charts">
      <el-card>
        <template #header>近7日销售趋势</template>
        <div ref="trendChartRef" style="height: 300px"></div>
      </el-card>

      <div class="dashboard__side-charts">
        <el-card>
          <template #header>闲置成交 Top5</template>
          <div v-loading="loadingTop">
            <div v-for="(item, i) in topProducts" :key="item.productId" class="dashboard__rank-item">
              <span class="dashboard__rank-num" :class="{ 'is-top': i < 3 }">{{ i + 1 }}</span>
              <span class="dashboard__rank-name">{{ item.productName }}</span>
              <span class="dashboard__rank-count">{{ item.totalSold }}件</span>
            </div>
            <el-empty v-if="!loadingTop && !topProducts.length" description="暂无数据" :image-size="60" />
          </div>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getDashboardOverview, getTopProducts, getTrend } from '@/api/dashboard'
import { useUserStore } from '@/stores/user'
import { ROLES, AUDIT_STATUS } from '@/utils/constants'

const userStore = useUserStore()
// 同一份接口，后端按操作者决定统计范围：学生只算自己的闲置，管理员算全平台
const isAdminView = computed(() => userStore.user?.role === ROLES.ADMIN)

const loadingOverview = ref(true)
const loadingTop = ref(true)
const overview = ref({})
const topProducts = ref([])
const trendData = ref([])
const trendChartRef = ref(null)
let trendChart = null

/** 金额统一保留两位小数；后端没返回时显示 0.00 而不是 blank */
function money(value) {
  return Number(value ?? 0).toFixed(2)
}

async function fetchOverview() {
  loadingOverview.value = true
  try {
    overview.value = await getDashboardOverview()
  } finally {
    loadingOverview.value = false
  }
}

async function fetchTopProducts() {
  loadingTop.value = true
  try {
    topProducts.value = await getTopProducts({ days: 7, limit: 5 })
  } finally {
    loadingTop.value = false
  }
}

async function fetchTrend() {
  trendData.value = await getTrend({ days: 7 })
  await nextTick()
  renderTrendChart()
}

function renderTrendChart() {
  if (!trendChartRef.value) return
  if (trendChart) trendChart.dispose()

  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 50, right: 20, top: 30, bottom: 30 },
    xAxis: {
      type: 'category',
      data: trendData.value.map(d => d.date.substring(5)),
      axisLabel: { fontSize: 12 }
    },
    yAxis: [
      { type: 'value', name: '订单数', axisLabel: { fontSize: 12 } },
      { type: 'value', name: '销售额', axisLabel: { fontSize: 12 } }
    ],
    series: [
      {
        name: '订单数',
        type: 'bar',
        data: trendData.value.map(d => d.orderCount),
        itemStyle: { color: '#8c6239', borderRadius: [4, 4, 0, 0] }
      },
      {
        name: '销售额',
        type: 'line',
        yAxisIndex: 1,
        data: trendData.value.map(d => d.salesAmount),
        smooth: true,
        itemStyle: { color: '#5b8c4a' },
        lineStyle: { width: 2 }
      }
    ]
  })
}

onMounted(() => {
  fetchOverview()
  fetchTopProducts()
  fetchTrend()
  window.addEventListener('resize', () => trendChart?.resize())
})

onUnmounted(() => {
  trendChart?.dispose()
  window.removeEventListener('resize', () => trendChart?.resize())
})
</script>

<style scoped>
.dashboard__group-title {
  margin: 0 0 var(--spacing-3);
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-semibold);
  color: var(--color-text-regular);
}
.dashboard__group-title:not(:first-child) {
  margin-top: var(--spacing-5);
}
/* 固定 4 列，卡片数不同的页面也能对齐，不会出现长短不一的行 */
.dashboard__cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--spacing-4);
  margin-bottom: var(--spacing-5);
}
.dashboard__cards:last-child {
  margin-bottom: 0;
}
.dashboard__card {
  text-align: center;
}
.dashboard__card.is-clickable {
  cursor: pointer;
}
.dashboard__card.is-clickable:hover {
  border-color: var(--color-primary-500);
}
.dashboard__card-value {
  font-size: var(--font-size-2xl);
  font-weight: var(--font-weight-bold);
  color: var(--color-primary-500);
  line-height: 1.3;
}
.dashboard__card-value--success { color: var(--color-success-500); }
.dashboard__card-value--warning { color: var(--color-warning-500); }
.dashboard__card-value--danger { color: var(--color-error-500); }
.dashboard__card-label {
  margin-top: var(--spacing-2);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.dashboard__charts {
  display: grid;
  grid-template-columns: 2fr 1fr;
  gap: var(--spacing-5);
}
.dashboard__rank-item {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
  padding: var(--spacing-3) 0;
}
.dashboard__rank-item + .dashboard__rank-item {
  border-top: var(--border-light);
}
.dashboard__rank-num {
  width: 22px;
  height: 22px;
  line-height: 22px;
  text-align: center;
  border-radius: var(--radius-full);
  background: var(--color-bg-input);
  font-size: var(--font-size-xs);
  color: var(--color-text-secondary);
}
.dashboard__rank-num.is-top {
  background: var(--color-primary-500);
  color: #fff;
}
.dashboard__rank-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.dashboard__rank-count {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

/* 内容区变窄后，图表上下叠着放更耐看 */
@media (max-width: 1080px) {
  .dashboard__charts {
    grid-template-columns: 1fr;
  }
}
</style>
