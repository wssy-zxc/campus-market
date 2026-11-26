<template>
  <div class="home">
    <!-- ===== hero ===== -->
    <section class="cm-hero">
      <div class="cm-wrap cm-hero__inner">
        <div>
          <h1 class="cm-hero__title cm-reveal" style="--d:.06s">
            把闲置，变成<em>下个月的奶茶钱</em>
          </h1>
          <p class="cm-hero__lead cm-reveal" style="--d:.12s">{{ heroLead }}</p>

          <div class="cm-hero__search cm-reveal" style="--d:.18s">
            <el-icon :size="18"><Search /></el-icon>
            <input
              v-model="heroKeyword"
              type="search"
              placeholder="搜搜看，宿舍楼里有没有你要的"
              aria-label="搜索闲置"
              @keyup.enter="doHeroSearch"
            />
            <button class="cm-btn cm-btn--primary" type="button" @click="doHeroSearch">搜索</button>
          </div>

          <div class="cm-hero__hot cm-reveal" style="--d:.24s">
            <span>热门：</span>
            <a v-for="name in hotCategories" :key="name" href="#" @click.prevent="pickCategory(name)">{{ name }}</a>
          </div>
        </div>

        <!-- promoted card: admin banners win, otherwise today's pick -->
        <div class="cm-hero__card cm-reveal" style="--d:.2s">
          <template v-if="banners.length">
            <div class="cm-hero__card-top">
              <span>平台活动</span>
              <span class="cm-hero__card-count">{{ banners.length }} 张</span>
            </div>
            <el-carousel class="cm-hero__slider" height="196px" :interval="5000" arrow="hover" indicator-position="none">
              <el-carousel-item v-for="item in banners" :key="item.id">
                <div class="cm-hero__slide" @click="goBanner(item)">
                  <img :src="item.image" :alt="item.title || '轮播图'" />
                  <div v-if="item.title" class="cm-hero__slide-caption">{{ item.title }}</div>
                </div>
              </el-carousel-item>
            </el-carousel>
          </template>

          <template v-else>
            <div class="cm-hero__card-top">
              <span>今日优选</span>
              <span v-if="featured?.canBargain === 1" class="cm-badge cm-badge--warn cm-hero__badge">可小刀</span>
            </div>
            <div class="cm-hero__card-media" @click="featured && goDetail(featured.id)">
              <img v-if="featured?.image" :src="featured.image" :alt="featured.name" />
            </div>
            <h3 @click="featured && goDetail(featured.id)">{{ featured?.name || '还没有闲置上架' }}</h3>
            <p>{{ featuredMeta }}</p>
            <div class="cm-hero__card-foot">
              <span v-if="featured" class="cm-price">
                <i>¥</i>{{ priceText(featured.price) }}
                <del v-if="featured.originalPrice">¥{{ priceText(featured.originalPrice) }}</del>
              </span>
              <span v-else class="cm-card__meta">成为第一个摆摊的人</span>
              <button class="cm-btn" type="button" @click="goPublish">去发布</button>
            </div>
          </template>
        </div>
      </div>
    </section>

    <!-- ===== category shortcuts ===== -->
    <div class="cm-wrap cm-quick">
      <div class="cm-quick__card">
        <a
          v-for="cat in categories" :key="cat.name"
          class="cm-quick__item"
          :class="{ 'is-active': activeCategory === cat.name }"
          href="#"
          :style="{ '--tint': cat.tint, '--icon': cat.icon }"
          @click.prevent="pickCategory(cat.name)"
        >
          <span class="cm-quick__icon">
            <el-icon :size="25"><component :is="cat.comp" /></el-icon>
          </span>
          <span>{{ cat.name }}</span>
        </a>
      </div>
    </div>

    <!-- ===== market ===== -->
    <main ref="marketRef" class="cm-wrap cm-section">
      <div class="cm-head">
        <div>
          <h2>{{ headTitle }}</h2>
          <p>{{ headSub }}</p>
        </div>
        <span v-if="activeCategory || searchKeyword" class="cm-head__more" @click="resetFilter">清空筛选</span>
      </div>

      <div class="cm-tabs">
        <button :class="{ 'is-active': !activeCategory }" @click="pickCategory('')">全部</button>
        <button
          v-for="name in categoryNames" :key="name"
          :class="{ 'is-active': activeCategory === name }"
          @click="pickCategory(name)"
        >{{ name }}</button>
      </div>

      <div class="cm-toolbar">
        <span class="cm-toolbar__count">
          <template v-if="loading && !sortedProducts.length">正在加载…</template>
          <template v-else>共 <b>{{ total }}</b> 件在售</template>
        </span>
        <select v-model="sort" class="cm-select" aria-label="排序方式">
          <option value="default">综合排序</option>
          <option value="new">最新发布</option>
          <option value="priceAsc">价格从低到高</option>
          <option value="priceDesc">价格从高到低</option>
        </select>
      </div>

      <div class="cm-grid">
        <template v-if="sortedProducts.length">
          <article
            v-for="item in sortedProducts" :key="item.id"
            class="cm-card"
            @click="goDetail(item.id)"
          >
            <div class="cm-card__media">
              <img v-if="item.image" :src="item.image" :alt="item.name" />
              <span v-if="item.status === 0" class="cm-badge cm-badge--muted">已下架</span>
              <span v-else-if="item.productCondition != null" class="cm-badge">{{ conditionLabel(item.productCondition) }}</span>
              <span v-if="item.canBargain === 1" class="cm-badge cm-badge--warn cm-badge--stack">可小刀</span>
              <button
                class="cm-card__fav"
                :class="{ 'is-on': favoriteIds.includes(item.id) }"
                type="button"
                :aria-label="favoriteIds.includes(item.id) ? '取消收藏' : '收藏'"
                @click.stop="toggleFav(item)"
              >{{ favoriteIds.includes(item.id) ? '♥' : '♡' }}</button>
            </div>
            <div class="cm-card__body">
              <h3 class="cm-card__title">{{ item.name }}</h3>
              <p class="cm-card__meta">{{ metaText(item) }}</p>
              <div class="cm-card__foot">
                <span class="cm-price">
                  <i>¥</i>{{ priceText(item.price) }}
                  <del v-if="item.originalPrice">¥{{ priceText(item.originalPrice) }}</del>
                </span>
                <button class="cm-card__buy" type="button" @click.stop="handleBuyNow(item.id)">立即购买</button>
              </div>
            </div>
          </article>
        </template>
        <!-- 加载中用等高的占位卡，不用白遮罩：遮罩会把整片列表刷白，看着像闪一下 -->
        <template v-else-if="loading">
          <article v-for="n in size" :key="`sk-${n}`" class="cm-card cm-card--skeleton">
            <div class="cm-card__media cm-sk-media"></div>
            <div class="cm-card__body">
              <div class="cm-sk-line" style="width: 78%"></div>
              <div class="cm-sk-line" style="width: 52%"></div>
              <div class="cm-sk-line" style="width: 36%; height: 16px"></div>
            </div>
          </article>
        </template>
        <el-empty v-else description="这一类暂时还没有闲置" />
      </div>

      <div v-if="total > size" class="cm-more">
        <el-pagination
          background
          layout="prev, pager, next"
          :current-page="page"
          :page-size="size"
          :total="total"
          @current-change="onPage"
        />
      </div>
    </main>

    <!-- ===== why us ===== -->
    <section class="cm-section--tint">
      <div class="cm-wrap">
        <div class="cm-head">
          <div>
            <h2>为什么选择 {{ siteName }}？</h2>
            <p>同校面交，当面验货，比快递省心</p>
          </div>
        </div>
        <div class="about__grid">
          <div class="about__card">
            <el-icon :size="30"><GoldMedal /></el-icon>
            <h3>真实闲置</h3>
            <p>同学一手闲置，来源清楚、成色透明，买得放心</p>
          </div>
          <div class="about__card">
            <el-icon :size="30"><Van /></el-icon>
            <h3>校内自提</h3>
            <p>约在食堂门口见面，当面验货、当场交易，不用等快递</p>
          </div>
          <div class="about__card">
            <el-icon :size="30"><Refresh /></el-icon>
            <h3>可以小刀</h3>
            <p>标注可议价的商品，当面还能再商量价格</p>
          </div>
          <div class="about__card">
            <el-icon :size="30"><Present /></el-icon>
            <h3>便宜好逛</h3>
            <p>几十块就能淘到宝，毕业甩卖季更划算</p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { Search, School, Monitor, Van, Mug, Handbag, Goods, PriceTag, GoldMedal, Refresh, Present } from '@element-plus/icons-vue'
import { getProducts } from '@/api/product'
import { addToCart } from '@/api/cart'
import { getFavoriteIds, toggleFavorite } from '@/api/favorite'
import { getBanners, getPublicSettings } from '@/api/site'
import { useUserStore } from '@/stores/user'
import { CAMPUS_CATEGORIES, CONDITION_LABELS } from '@/utils/constants'
import { readCache, writeCache } from '@/utils/viewCache'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const marketRef = ref(null)
const loading = ref(true)
const products = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(12)
/** sorting runs on the loaded page only: the list API has no sort param */
const sort = ref('default')
const activeCategory = ref(route.query.category || '')
const searchKeyword = ref(route.query.keyword || '')
const heroKeyword = ref(route.query.keyword || '')
const favoriteIds = ref([])

/**
 * 列表缓存。从详情页返回时组件会重新挂载，如果没有缓存，
 * 这一瞬间列表是空的：整片卡片被清掉、页面变矮、滚动位置也被挤到别处，
 * 看起来就是「退出去闪一下」。有缓存就先拿上次的数据铺满，再后台刷新。
 */
const LIST_CACHE_KEY = 'homeProducts'
const currentKey = () => [activeCategory.value, searchKeyword.value, page.value, size.value].join('|')
const cachedList = readCache(LIST_CACHE_KEY)
if (cachedList && cachedList.key === currentKey()) {
  products.value = cachedList.list
  total.value = cachedList.total
  loading.value = false
}

const banners = ref([])
const settings = ref({})
const siteName = computed(() => settings.value.site_name || '校园集市')

const categories = [
  { name: CAMPUS_CATEGORIES[0], comp: School, tint: '#f5efe5', icon: '#a8845c' },
  { name: CAMPUS_CATEGORIES[1], comp: Monitor, tint: '#f2ede8', icon: '#8a7566' },
  { name: CAMPUS_CATEGORIES[2], comp: Van, tint: '#f8f2ea', icon: '#b58747' },
  { name: CAMPUS_CATEGORIES[3], comp: Mug, tint: '#f2efea', icon: '#94836e' },
  { name: CAMPUS_CATEGORIES[4], comp: Handbag, tint: '#f4eeee', icon: '#a4797a' },
  { name: CAMPUS_CATEGORIES[5], comp: Goods, tint: '#f7efeb', icon: '#b5806b' },
  { name: CAMPUS_CATEGORIES[6], comp: PriceTag, tint: '#f3ece2', icon: '#8c6239' }
]
const categoryNames = CAMPUS_CATEGORIES
const hotCategories = [CAMPUS_CATEGORIES[0], CAMPUS_CATEGORIES[2], CAMPUS_CATEGORIES[1], CAMPUS_CATEGORIES[3], CAMPUS_CATEGORIES[5]]

const heroLead = computed(
  () => settings.value.site_slogan || '教材笔记、代步单车、数码外设 —— 同校同城面交自提，不走快递也能成交。'
)

const featured = computed(() => products.value[0] || null)
const featuredMeta = computed(() => {
  if (!featured.value) return '发布第一件闲置试试'
  const parts = [conditionLabel(featured.value.productCondition), featured.value.tradePlace].filter(Boolean)
  return parts.join(' · ') || featured.value.description || '刚刚上架'
})

const headTitle = computed(() => (activeCategory.value || searchKeyword.value ? '筛选结果' : '今天楼里的新鲜货'))
const headSub = computed(() => {
  if (searchKeyword.value) return `关键词「${searchKeyword.value}」`
  if (activeCategory.value) return activeCategory.value
  return '刚刚上架，手慢无'
})

const sortedProducts = computed(() => {
  const list = [...products.value]
  if (sort.value === 'new') {
    list.sort((a, b) => String(b.createdAt || '').localeCompare(String(a.createdAt || '')))
  } else if (sort.value === 'priceAsc' || sort.value === 'priceDesc') {
    const dir = sort.value === 'priceAsc' ? 1 : -1
    list.sort((a, b) => (Number(a.price) - Number(b.price)) * dir)
  }
  return list
})

async function fetchProducts() {
  // 命中原有缓存时不进加载态：数据在后台换，页面高度和滚动位置都不动
  const key = currentKey()
  // 同一筛选条件下已有数据就不进加载态：数据在后台换，高度和滚动位置都不动
  const hit = readCache(LIST_CACHE_KEY)
  const hitCache = !!hit && hit.key === key && products.value.length > 0
  if (!hitCache) loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    } else if (activeCategory.value) {
      params.category = activeCategory.value
    }
    const data = await getProducts(params)
    products.value = data.list
    total.value = data.total
    writeCache(LIST_CACHE_KEY, { key, list: data.list, total: data.total })
  } catch (e) {
    console.warn('load products failed', e)
  } finally { loading.value = false }
}

/** banners and settings are decoration: never block the product list */
async function fetchPlatformContent() {
  try {
    banners.value = await getBanners()
  } catch (e) {
    console.warn('load banners failed', e)
  }
  try {
    settings.value = await getPublicSettings()
  } catch (e) {
    console.warn('load site settings failed', e)
  }
}

async function fetchFavoriteIds() {
  if (!userStore.isLoggedIn) { favoriteIds.value = []; return }
  try {
    favoriteIds.value = await getFavoriteIds() || []
  } catch (e) {
    console.warn('load favorite ids failed', e)
  }
}

async function toggleFav(item) {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  try {
    await toggleFavorite(item.id)
    favoriteIds.value = await getFavoriteIds() || []
  } catch (e) {
    console.warn('toggle favorite failed', e)
  }
}

function pickCategory(name) {
  activeCategory.value = activeCategory.value === name ? '' : name
  if (activeCategory.value) searchKeyword.value = ''
  page.value = 1
  updateQuery()
  fetchProducts()
  // keep viewport where it is; filtering must not jump
}

function resetFilter() {
  activeCategory.value = ''
  searchKeyword.value = ''
  page.value = 1
  updateQuery()
  fetchProducts()
}

function doHeroSearch() {
  searchKeyword.value = heroKeyword.value.trim()
  activeCategory.value = ''
  page.value = 1
  updateQuery()
  fetchProducts()
  scrollToMarket()
}

/** keep the url shareable for keyword / category */
function updateQuery() {
  const query = {}
  if (searchKeyword.value) query.keyword = searchKeyword.value
  if (activeCategory.value) query.category = activeCategory.value
  router.replace({ query })
}

function onPage(p) {
  page.value = p
  fetchProducts()
  scrollToMarket()
}

function scrollToMarket() {
  marketRef.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function priceText(value) {
  const n = Number(value)
  if (Number.isNaN(n)) return value
  return Number.isInteger(n) ? String(n) : n.toFixed(2)
}

function conditionLabel(c) {
  return CONDITION_LABELS[c] != null ? CONDITION_LABELS[c] : ''
}

function metaText(item) {
  const parts = [conditionLabel(item.productCondition), item.tradePlace].filter(Boolean)
  return parts.join(' · ') || item.description || '暂无描述'
}

function goBanner(item) {
  const link = item.link
  if (!link) return
  if (/^https?:\/\//i.test(link)) {
    window.open(link, '_blank', 'noopener')
  } else {
    router.push(link)
  }
}

function goDetail(id) { router.push(`/product/${id}`) }

function goPublish() {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  router.push('/admin/product')
}

/**
 * 直接去付款：把闲置放进购物车后立刻跳结算页，不经过购物车页。
 * 和详情页「立即购买」走的是同一条链路（POST /cart 拿 cart.id → /checkout?ids=）。
 *
 * 带 buyNow=1 是告诉结算页「这是立即购买」，别去刷顶栏的购物车角标 ——
 * 立即购买本身就是直接结算，角标上冒出个 1 会让人以为商品留在购物车里了。
 */
async function handleBuyNow(productId) {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  const cart = await addToCart({ productId })
  router.push(`/checkout?ids=${cart.id}&buyNow=1`)
}

watch(() => route.query.keyword, (val) => {
  const next = val || ''
  if (next === searchKeyword.value) return
  searchKeyword.value = next
  heroKeyword.value = next
  activeCategory.value = ''
  page.value = 1
  fetchProducts()
})
watch(() => route.query.category, (val) => {
  const next = val || ''
  if (next === activeCategory.value) return
  activeCategory.value = next
  searchKeyword.value = ''
  page.value = 1
  fetchProducts()
})
watch(() => userStore.isLoggedIn, fetchFavoriteIds)

onMounted(() => {
  searchKeyword.value = route.query.keyword || ''
  heroKeyword.value = searchKeyword.value
  activeCategory.value = route.query.category || ''
  sort.value = 'default'
  fetchPlatformContent()
  fetchProducts()
  fetchFavoriteIds()
})
</script>

<style scoped>
.home { min-height: 100%; }

/* ===== 加载占位卡 ===== */
.cm-card--skeleton {
  cursor: default;
  pointer-events: none;
}
.cm-card--skeleton:hover {
  transform: none;
  box-shadow: none;
  border-color: var(--color-border-light);
}
.cm-sk-media { background: #f1ece4; }
.cm-sk-line {
  height: 12px;
  border-radius: 6px;
  background: #f1ece4;
  animation: cm-sk-pulse 1.1s ease-in-out infinite;
}
@keyframes cm-sk-pulse {
  50% { opacity: 0.55; }
}

/* ===== hero ===== */
.cm-hero {
  background: #faf4ea;
  border-bottom: 1px solid #f0e6d8;
  padding: var(--spacing-16) 0 104px;
}
.cm-hero__inner {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: var(--spacing-12);
  align-items: center;
}
.cm-hero__title {
  margin-top: 0;
  font-size: clamp(30px, 4vw, 46px);
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: -0.02em;
}
.cm-hero__title em { font-style: normal; color: #b8703f; }
.cm-hero__lead {
  margin-top: var(--spacing-4);
  max-width: 46ch;
  font-size: var(--font-size-md);
  color: var(--color-text-regular);
}
.cm-hero__search {
  display: flex;
  align-items: center;
  gap: var(--spacing-2);
  max-width: 520px;
  margin-top: var(--spacing-6);
  padding: 6px 6px 6px var(--spacing-5);
  background: #fff;
  border: 1px solid #e8e0d6;
  border-radius: var(--radius-md);
}
.cm-hero__search :deep(.el-icon) { color: var(--color-text-secondary); flex: none; }
.cm-hero__search input {
  flex: 1;
  min-width: 0;
  border: 0;
  background: transparent;
  outline: none;
  font-size: var(--font-size-base);
  font-family: inherit;
  color: var(--color-text-primary);
}
.cm-hero__search input::placeholder { color: var(--color-text-placeholder); }
.cm-hero__search .cm-btn { border-radius: var(--radius-sm); height: 38px; }

.cm-hero__hot {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: var(--spacing-3);
  margin-top: var(--spacing-5);
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}
.cm-hero__hot a {
  padding: 3px 12px;
  border-radius: var(--radius-full);
  background: #fff;
  border: 1px solid #ebe0d0;
  color: var(--color-primary-500);
  font-size: var(--font-size-xs);
  transition: border-color var(--duration-fast);
}
.cm-hero__hot a:hover { border-color: var(--color-primary-300); }

/* floating card on the right */
.cm-hero__card {
  width: 264px;
  padding: var(--spacing-4);
  background: var(--color-bg-card);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-base);
}
.cm-hero__card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--spacing-3);
}
.cm-hero__card-top span { font-size: var(--font-size-xs); color: var(--color-text-secondary); }
.cm-hero__badge { position: static; }
.cm-hero__slider { border-radius: var(--radius-md); overflow: hidden; }
.cm-hero__slide { position: relative; width: 100%; height: 100%; cursor: pointer; }
.cm-hero__slide img { width: 100%; height: 100%; object-fit: cover; }
.cm-hero__slide-caption {
  position: absolute; left: 0; right: 0; bottom: 0;
  padding: 14px 16px; color: #fff; font-size: var(--font-size-base); font-weight: 600;
  background: linear-gradient(transparent, rgba(0, 0, 0, 0.55));
}
.cm-hero__card-media {
  height: 132px;
  border-radius: var(--radius-lg);
  background: var(--color-primary-50);
  display: grid;
  place-items: center;
  overflow: hidden;
  cursor: pointer;
}
.cm-hero__card-media img { width: 100%; height: 100%; object-fit: cover; }
.cm-hero__card h3 {
  margin-top: var(--spacing-4);
  font-size: var(--font-size-base);
  font-weight: 600;
  line-height: 1.4;
  cursor: pointer;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.cm-hero__card h3:hover { color: var(--color-primary-500); }
.cm-hero__card p { margin-top: var(--spacing-1); font-size: var(--font-size-xs); color: var(--color-text-secondary); }
.cm-hero__card-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--spacing-2);
  margin-top: var(--spacing-4);
  padding-top: var(--spacing-3);
  border-top: 1px solid var(--color-border-light);
}

/* ===== category shortcuts ===== */
.cm-quick { margin-top: -64px; position: relative; z-index: 2; }
.cm-quick__card {
  background: var(--color-bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border-light);
  box-shadow: var(--shadow-base);
  padding: var(--spacing-5) var(--spacing-4);
  display: grid;
  grid-template-columns: repeat(7, 1fr);
  gap: var(--spacing-2);
}
.cm-quick__item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--spacing-3);
  padding: var(--spacing-3) var(--spacing-2);
  border-radius: var(--radius-lg);
  transition: background var(--duration-fast);
}
.cm-quick__item:hover, .cm-quick__item.is-active { background: var(--color-primary-50); }
.cm-quick__icon {
  width: 50px;
  height: 50px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--tint, #f5efe5);
  color: var(--icon, #a8845c);
  transition: transform var(--duration-normal) var(--ease-default);
}
.cm-quick__item:hover .cm-quick__icon, .cm-quick__item.is-active .cm-quick__icon { transform: translateY(-3px); }
.cm-quick__item > span:last-child { font-size: var(--font-size-sm); color: var(--color-text-regular); }
.cm-quick__item.is-active > span:last-child { color: var(--color-primary-500); font-weight: 500; }

/* ===== why us ===== */
.about__grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--spacing-5);
}
.about__card {
  background: var(--color-bg-card);
  border: 1px solid var(--color-border-light);
  border-radius: var(--radius-lg);
  padding: var(--spacing-6) var(--spacing-5);
  color: var(--color-primary-500);
  transition: transform var(--duration-normal) var(--ease-default), box-shadow var(--duration-normal) var(--ease-default);
}
.about__card:hover { transform: translateY(-3px); box-shadow: var(--shadow-base); }
.about__card h3 { margin: var(--spacing-3) 0 var(--spacing-2); font-size: var(--font-size-base); font-weight: 600; color: var(--color-text-primary); }
.about__card p { font-size: var(--font-size-sm); color: var(--color-text-secondary); line-height: 1.7; }

.cm-card__fav {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border: 0;
  border-radius: 50%;
  cursor: pointer;
  background: rgba(255, 255, 255, 0.92);
  color: var(--color-text-secondary);
  font-size: 15px;
  line-height: 1;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.08);
  transition: color var(--duration-fast), transform var(--duration-fast);
}
.cm-card__fav:hover { color: var(--color-price); transform: scale(1.12); }
.cm-card__fav.is-on { color: var(--color-price); }

.cm-head__more { cursor: pointer; font-size: var(--font-size-sm); color: var(--color-primary-500); }
.cm-head__more:hover { text-decoration: underline; }

.cm-more { margin-top: var(--spacing-8); }
.cm-more :deep(.btn-prev), .cm-more :deep(.btn-next) { background: var(--color-bg-card); }

@media (max-width: 1024px) {
  .cm-hero { padding: var(--spacing-12) 0 96px; }
  .cm-hero__inner { grid-template-columns: 1fr; gap: var(--spacing-8); }
  .cm-hero__card { display: none; }
  .cm-quick__card { grid-template-columns: repeat(4, 1fr); }
  .about__grid { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 640px) {
  .cm-hero { padding: var(--spacing-10) 0 88px; }
  .cm-quick { margin-top: -56px; }
  .cm-quick__card { grid-template-columns: repeat(3, 1fr); padding: var(--spacing-4) var(--spacing-2); }
  .cm-quick__icon { width: 42px; height: 42px; }
  .cm-quick__item > span:last-child { font-size: var(--font-size-xs); }
  .about__grid { grid-template-columns: 1fr; }
}
</style>
