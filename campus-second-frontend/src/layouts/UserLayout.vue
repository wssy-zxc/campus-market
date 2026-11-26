<template>
  <div class="layout">
    <!-- topbar: latest platform announcement -->
    <div v-if="topNotice" class="cm-topbar">
      <div class="cm-topbar__inner">
        <span class="cm-topbar__text" @click="noticeVisible = true">
          <b>公告</b> {{ topNotice.title }}
        </span>
        <div class="cm-topbar__links">
          <span v-if="announcements.length > 1" @click="noticeVisible = true">
            全部 {{ announcements.length }} 条
          </span>
          <span @click="goPublish">发布闲置</span>
          <a v-if="serviceEmail" :href="`mailto:${serviceEmail}`">联系客服</a>
        </div>
      </div>
    </div>

    <header class="cm-nav">
      <div class="cm-nav__inner">
        <router-link to="/" class="cm-logo">
          <span class="cm-logo__mark"><img src="/logo.png" alt="校园集市" /></span>
          <span class="cm-logo__text"><b>{{ siteName }}</b><i>CAMPUS MARKET</i></span>
        </router-link>

        <nav class="cm-nav__links">
          <router-link to="/" :class="{ 'is-active': isHome }">逛市集</router-link>
          <a href="#" @click.prevent="goPublish">发布闲置</a>
          <router-link v-if="userStore.isLoggedIn" to="/favorites" :class="{ 'is-active': route.path === '/favorites' }">收藏夹</router-link>
          <router-link v-if="userStore.isLoggedIn" to="/orders" :class="{ 'is-active': route.path === '/orders' }">我的订单</router-link>
          <router-link v-if="isStudentRole" to="/my-reviews" :class="{ 'is-active': route.path === '/my-reviews' }">我的评价</router-link>
          <router-link v-if="isStudentRole" to="/admin/messages" :class="{ 'is-active': route.path === '/admin/messages' }">
            消息
            <span v-if="chatUnread" class="cm-nav__badge">{{ chatUnread > 99 ? '99+' : chatUnread }}</span>
          </router-link>
        </nav>

        <div class="cm-nav__search">
          <el-input
            v-model="keyword"
            placeholder="搜索闲置好物"
            :prefix-icon="Search"
            clearable
            @keyup.enter="doSearch"
            @clear="doSearch"
          />
        </div>

        <button class="cm-burger" type="button" aria-label="展开菜单" aria-expanded="false" @click="menuOpen = !menuOpen"><span></span></button>

        <div class="cm-nav__actions">
          <el-tooltip content="购物车" placement="bottom">
            <span class="cm-nav__icon" @click="$router.push('/cart')">
              <el-badge :value="cartStore.totalCount" :hidden="!cartStore.totalCount" :max="99">
                <el-icon :size="20"><ShoppingCart /></el-icon>
              </el-badge>
            </span>
          </el-tooltip>

          <el-tooltip v-if="userStore.isLoggedIn" content="消息中心" placement="bottom">
            <span class="cm-nav__icon" @click="$router.push('/notifications')">
              <el-badge :value="unreadCount" :hidden="!unreadCount" :max="99">
                <el-icon :size="20"><Bell /></el-icon>
              </el-badge>
            </span>
          </el-tooltip>

          <template v-if="userStore.isLoggedIn">
            <el-dropdown trigger="click" @command="handleCmd">
              <span class="cm-nav__user">
                <span class="cm-avatar">
                  <img v-if="userStore.user?.avatar" :src="userStore.user.avatar" alt="" />
                  <template v-else>{{ (userStore.user?.username || 'U').slice(0, 1).toUpperCase() }}</template>
                </span>
                <span class="cm-nav__name">{{ userStore.user?.username }}</span>
                <el-icon :size="12"><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                  <el-dropdown-item command="orders">我的订单</el-dropdown-item>
                  <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                  <el-dropdown-item v-if="isStudentRole" command="my-reviews">我的评价</el-dropdown-item>
                  <el-dropdown-item command="avatar" divided>更换头像</el-dropdown-item>
                  <el-dropdown-item v-if="isManager" command="admin">
                    {{ isAdmin ? '管理后台' : '我的闲置' }}
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link class="cm-btn cm-btn--ghost" to="/login">登录</router-link>
            <router-link class="cm-btn cm-btn--primary" to="/register">注册</router-link>
          </template>
        </div>
      </div>

      <!-- collapsed menu on narrow screens -->
      <div v-if="menuOpen" class="cm-nav__drawer">
        <router-link to="/">逛市集</router-link>
        <a href="#" @click.prevent="goPublish">发布闲置</a>
        <router-link v-if="userStore.isLoggedIn" to="/favorites">收藏夹</router-link>
        <router-link v-if="userStore.isLoggedIn" to="/orders">我的订单</router-link>
        <router-link v-if="isStudentRole" to="/my-reviews">我的评价</router-link>
      </div>
    </header>

    <main class="main">
      <router-view />
    </main>

    <footer class="cm-footer">
      <div class="cm-wrap">
        <div class="cm-footer__grid">
          <div>
            <router-link to="/" class="cm-logo">
              <span class="cm-logo__mark"><img src="/logo.png" alt="校园集市" /></span>
              <span class="cm-logo__text"><b>{{ siteName }}</b><i>CAMPUS MARKET</i></span>
            </router-link>
            <p class="cm-footer__about">{{ settings.site_slogan || '校园闲置好物，便宜又靠谱' }}</p>
          </div>
          <div>
            <h4>逛一逛</h4>
            <ul>
              <li><router-link to="/">全部闲置</router-link></li>
              <li><a href="#" @click.prevent="goCategory('教材书籍')">教材书籍</a></li>
              <li><a href="#" @click.prevent="goCategory('自行车')">自行车</a></li>
              <li><a href="#" @click.prevent="goCategory('数码电子')">数码电子</a></li>
            </ul>
          </div>
          <div>
            <h4>我的</h4>
            <ul>
              <li><a href="#" @click.prevent="goPublish">发布闲置</a></li>
              <li><router-link to="/orders">我的订单</router-link></li>
              <li><router-link to="/favorites">我的收藏</router-link></li>
              <li><router-link to="/notifications">消息中心</router-link></li>
            </ul>
          </div>
          <div>
            <h4>账号</h4>
            <ul>
              <li><router-link to="/login">登录</router-link></li>
              <li><router-link to="/register">注册</router-link></li>
              <li><router-link to="/profile">个人中心</router-link></li>
              <li><a v-if="serviceEmail" :href="`mailto:${serviceEmail}`">联系客服</a></li>
            </ul>
          </div>
        </div>

        <div class="cm-footer__bar">
          <span>&copy; 2026 {{ siteName }} · 校园二手交易平台</span>
        </div>
      </div>
    </footer>

    <el-backtop :right="30" :bottom="30" />

    <!-- announcement list -->
    <el-dialog v-model="noticeVisible" title="平台公告" width="560px">
      <div v-for="item in announcements" :key="item.id" class="notice-item" @click="openNotice(item)">
        <div class="notice-item__title">
          <el-tag v-if="item.isTop === 1" size="small" type="danger" effect="plain">置顶</el-tag>
          {{ item.title }}
        </div>
        <div class="notice-item__time">{{ formatTime(item.createdAt) }}</div>
      </div>
    </el-dialog>

    <el-dialog v-model="detailVisible" :title="currentNotice.title" width="520px">
      <div class="notice-detail">{{ currentNotice.content }}</div>
      <div class="notice-detail__time">{{ formatTime(currentNotice.createdAt) }}</div>
    </el-dialog>

    <!-- avatar upload -->
    <el-dialog v-model="avatarVisible" title="更换头像" width="420px" align-center>
      <div class="avatar-dialog">
        <el-avatar :size="80" :src="previewAvatar || userStore.user?.avatar || defaultAvatar" />
        <el-upload :show-file-list="false" :auto-upload="false" accept="image/*" :on-change="onAvatarFile">
          <el-button type="primary">选择图片</el-button>
        </el-upload>
        <span class="avatar-dialog__tip">支持 jpg/png 等常见图片格式</span>
      </div>
      <template #footer>
        <el-button @click="avatarVisible = false">取消</el-button>
        <el-button type="primary" :loading="avatarUploading" @click="submitAvatar">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ShoppingCart, Search, Bell, ArrowDown } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useCartStore } from '@/stores/cart'
import { canManage, isAdmin as isAdminRole, isStudent } from '@/utils/constants'
import { uploadAvatar } from '@/api/user'
import { getUnreadCount } from '@/api/notification'

import { getAnnouncements, getPublicSettings } from '@/api/site'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const cartStore = useCartStore()

const keyword = ref(route.query.keyword || '')
const menuOpen = ref(false)
/** logged in users can open the backend: students see their own stuff, admins run the platform */
const isManager = computed(() => canManage(userStore.user?.role))
const isAdmin = computed(() => isAdminRole(userStore.user?.role))
const isStudentRole = computed(() => isStudent(userStore.user?.role))
const isHome = computed(() => route.path === '/' && !route.query.keyword)

// unread notification count for the bell badge
const unreadCount = ref(0)
// unread chat badge is kept in the user store so message pages can refresh it instantly
const chatUnread = computed(() => userStore.chatUnread)

// site name / slogan come from admin settings, fall back to defaults
const settings = ref({})
const siteName = computed(() => settings.value.site_name || '校园集市')
const serviceEmail = computed(() => settings.value.service_email || '')

const defaultAvatar = '/default-avatar.svg'
const avatarVisible = ref(false)
const avatarUploading = ref(false)
const avatarFile = ref(null)
const previewAvatar = ref('')

const announcements = ref([])
const noticeVisible = ref(false)
const detailVisible = ref(false)
const currentNotice = ref({})
const topNotice = computed(() => announcements.value[0] || null)

function doSearch() {
  router.push({ path: '/', query: { keyword: keyword.value || undefined } })
}
function goCategory(name) {
  router.push({ path: '/', query: { category: name } })
}
function goPublish() {
  if (!userStore.isLoggedIn) { router.push('/login'); return }
  router.push('/admin/product')
}
function handleCmd(cmd) {
  if (cmd === 'profile') router.push('/profile')
  if (cmd === 'orders') router.push('/orders')
  if (cmd === 'favorites') router.push('/favorites')
  if (cmd === 'my-reviews') router.push('/my-reviews')
  if (cmd === 'admin') router.push('/admin')
  if (cmd === 'avatar') { avatarVisible.value = true }
  if (cmd === 'logout') { userStore.logout(); router.push('/') }
}

function onAvatarFile(file) {
  avatarFile.value = file.raw
  previewAvatar.value = URL.createObjectURL(file.raw)
}

async function submitAvatar() {
  if (!avatarFile.value) {
    ElMessage.warning('请先选择图片')
    return
  }
  avatarUploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', avatarFile.value)
    const path = await uploadAvatar(fd)
    userStore.updateUser({ avatar: path })
    ElMessage.success('头像已更新')
    avatarVisible.value = false
    previewAvatar.value = ''
    avatarFile.value = null
  } finally {
    avatarUploading.value = false
  }
}

async function fetchSiteSettings() {
  try {
    settings.value = await getPublicSettings()
  } catch (e) {
    console.warn('load site settings failed', e)
  }
}

/** announcements are optional decoration: a failure should never break browsing */
async function fetchAnnouncements() {
  try {
    announcements.value = await getAnnouncements(10) || []
  } catch (e) {
    console.warn('load announcements failed', e)
  }
}

async function fetchUnread() {
  if (!userStore.isLoggedIn) return
  try {
    const data = await getUnreadCount()
    unreadCount.value = data?.count || 0
  } catch (e) {
    console.warn('load unread count failed', e)
  }
  // chat unread lives in the user store; refresh it together with the notification badge
  await userStore.refreshChatUnread()
}
function openNotice(item) {
  currentNotice.value = item
  noticeVisible.value = false
  detailVisible.value = true
}

function formatTime(time) {
  if (!time) return ''
  return String(time).replace('T', ' ').slice(0, 16)
}

/** refresh unread count on navigation so the badge clears after reading */
watch(() => route.fullPath, fetchUnread)
watch(() => route.query.keyword, (val) => { keyword.value = val || '' })
// 登录/退出都换了一套数据：登录后拉自己的购物车与未读，退出后清掉角标
watch(() => userStore.isLoggedIn, (logged) => {
  if (logged) {
    cartStore.fetchCart()
    fetchUnread()
  } else {
    cartStore.reset()
    unreadCount.value = 0
  }
})

onMounted(() => {
  if (userStore.isLoggedIn) cartStore.fetchCart()
  fetchUnread()
  fetchSiteSettings()
  fetchAnnouncements()
})
</script>

<style scoped>
/* Sticky footer: the page is one viewport tall at minimum, plus room for the
   footer itself. Without the extra offset a short page ends up taller than the
   viewport, so min-height is already satisfied and the footer floats inside the
   first screen instead of below it. */
.layout {
  min-height: calc(100vh + var(--layout-footer-h, 298px));
  display: flex;
  flex-direction: column;
}

/* ===== topbar ===== */
.cm-topbar { background: #f3ece2; color: var(--color-text-secondary); border-bottom: 1px solid var(--color-border-light); font-size: var(--font-size-xs); }
.cm-topbar__inner { width: min(1180px, 100% - 48px); margin-inline: auto; display: flex; align-items: center; justify-content: space-between; gap: var(--spacing-4); height: 34px; }
.cm-topbar__text { cursor: pointer; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.cm-topbar__text:hover { color: var(--color-text-primary); }
.cm-topbar b { color: var(--color-primary-500); font-weight: 600; margin-right: 6px; }
.cm-topbar__links { display: flex; gap: var(--spacing-4); flex: none; }
.cm-topbar__links span { cursor: pointer; }
.cm-topbar__links a:hover, .cm-topbar__links span:hover { color: var(--color-text-primary); }

/* ===== nav ===== */
.cm-nav { position: sticky; top: 0; z-index: 100; background: var(--color-bg-card); border-bottom: 1px solid var(--color-border-light); }
.cm-nav__inner { width: min(1180px, 100% - 48px); margin-inline: auto; height: 66px; display: flex; align-items: center; gap: var(--spacing-5); }

.cm-logo { display: flex; align-items: center; gap: var(--spacing-2); flex: none; color: var(--color-text-primary); }
.cm-logo__mark { width: 38px; height: 38px; border-radius: var(--radius-md); background: var(--color-bg-card); border: 1px solid var(--color-border-light); box-shadow: var(--shadow-sm); display: grid; place-items: center; overflow: hidden; flex: none; }
.cm-logo__mark img { width: 100%; height: 100%; object-fit: cover; display: block; }
.cm-logo__text b { display: block; font-size: var(--font-size-md); font-weight: 700; line-height: 1.2; }
.cm-logo__text i { display: block; font-style: normal; font-size: 10px; letter-spacing: 0.14em; color: var(--color-text-secondary); }

.cm-nav__links { display: flex; gap: var(--spacing-1); }
.cm-nav__links a { padding: 8px var(--spacing-3); border-radius: var(--radius-md); font-size: var(--font-size-base); color: var(--color-text-regular); transition: background var(--duration-fast), color var(--duration-fast); }
.cm-nav__links a:hover { background: var(--color-primary-50); color: var(--color-primary-500); }
.cm-nav__links a.is-active { color: var(--color-primary-500); font-weight: 600; background: var(--color-primary-50); }
/* unread badge on the chat nav link */
.cm-nav__badge { display: inline-block; min-width: 16px; height: 16px; padding: 0 4px; margin-left: 4px; border-radius: 8px; background: var(--color-danger, #f56c6c); color: #fff; font-size: 11px; line-height: 16px; text-align: center; vertical-align: 1px; }

.cm-nav__search { flex: 1; min-width: 0; max-width: 240px; }
.cm-nav__search :deep(.el-input__wrapper) { border-radius: var(--radius-md); background: var(--color-bg-input); box-shadow: none; border: 1px solid transparent; }
.cm-nav__search :deep(.el-input__wrapper:hover) { border-color: var(--color-primary-200); }
.cm-nav__search :deep(.el-input__wrapper.is-focus) { background: #fff; border-color: var(--color-primary-400); }

.cm-nav__actions { margin-left: auto; display: flex; align-items: center; gap: var(--spacing-2); flex: none; }
.cm-nav__icon { width: 36px; height: 36px; display: grid; place-items: center; border-radius: var(--radius-md); color: var(--color-text-regular); cursor: pointer; transition: background var(--duration-fast), color var(--duration-fast); }
.cm-nav__icon:hover { background: var(--color-primary-50); color: var(--color-primary-500); }
.cm-nav__user { display: flex; align-items: center; gap: var(--spacing-2); padding: 4px var(--spacing-2); border-radius: var(--radius-md); cursor: pointer; outline: none; }
.cm-nav__user:hover { background: var(--color-primary-50); }
.cm-nav__name { font-size: var(--font-size-sm); color: var(--color-text-regular); max-width: 90px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

.cm-burger { display: none; width: 38px; height: 38px; border: 1px solid var(--color-border); border-radius: var(--radius-md); background: var(--color-bg-card); cursor: pointer; place-items: center; margin-left: auto; }
.cm-burger span { display: block; width: 16px; height: 1.6px; background: var(--color-text-primary); box-shadow: 0 5px 0 var(--color-text-primary), 0 -5px 0 var(--color-text-primary); }
.cm-nav__drawer { display: none; }

/* 内容区吃掉所有剩余空间，页脚自然被压在页面底部。
   padding-bottom 给内容和页脚之间留出固定间距（原来靠页脚 margin-top 撑，那样会跟着内容高度变）。 */
.main {
  flex: 1 0 auto;
  padding-bottom: var(--spacing-16);
}

/* ===== footer ===== */
/* margin-top:auto 是兜底：内容再短也把页脚推到 .layout 的下沿 */
.cm-footer {
  margin-top: auto;
  background: #31281f;
  color: #a89b8d;
  padding-top: var(--spacing-12);
}
.cm-footer__grid { display: grid; grid-template-columns: 1.7fr repeat(3, 1fr); gap: var(--spacing-10); }
.cm-footer .cm-logo__mark { background: rgba(255, 255, 255, 0.08); border-color: rgba(255, 255, 255, 0.14); box-shadow: none; }
.cm-footer .cm-logo__text b { color: #fff; }
.cm-footer .cm-logo__text i { color: #84776a; }
.cm-footer__about { max-width: 36ch; margin-top: var(--spacing-4); font-size: var(--font-size-sm); line-height: 1.8; }
.cm-footer h4 { font-size: var(--font-size-base); font-weight: 600; color: #fff; margin-bottom: var(--spacing-4); }
.cm-footer li + li { margin-top: 10px; }
.cm-footer li a { font-size: var(--font-size-sm); color: #a89b8d; transition: color var(--duration-fast); }
.cm-footer li a:hover { color: #fff; }
.cm-footer__bar { display: flex; flex-wrap: wrap; gap: var(--spacing-3); justify-content: space-between; margin-top: var(--spacing-10); padding: var(--spacing-5) 0; border-top: 1px solid rgba(255, 255, 255, 0.1); font-size: var(--font-size-xs); color: #84776a; }

.notice-item { padding: 12px 0; border-bottom: 1px solid var(--color-border-light); cursor: pointer; }
.notice-item:hover .notice-item__title { color: var(--color-primary-500); }
.notice-item__title { color: var(--color-text-primary); font-size: var(--font-size-base); display: flex; align-items: center; gap: 6px; }
.notice-item__time { margin-top: 4px; color: var(--color-text-secondary); font-size: var(--font-size-xs); }
.notice-detail { color: var(--color-text-regular); line-height: 1.8; white-space: pre-wrap; }
.notice-detail__time { margin-top: var(--spacing-3); color: var(--color-text-secondary); font-size: var(--font-size-xs); }

.avatar-dialog { display: flex; flex-direction: column; align-items: center; gap: var(--spacing-4); padding: 8px 0; }
.avatar-dialog__tip { font-size: var(--font-size-xs); color: var(--color-text-secondary); }

@media (max-width: 1024px) {
  .cm-nav__search { display: none; }
  .cm-footer__grid { grid-template-columns: 1fr 1fr; gap: var(--spacing-8); }
}
@media (max-width: 880px) {
  .cm-nav__links, .cm-nav__search { display: none; }
  .cm-burger { display: grid; order: 9; }
  .cm-nav__inner { position: relative; }
  .cm-nav__actions { margin-left: var(--spacing-2); }
  /* overlay drawer: floats above the page instead of pushing content down */
  .cm-nav__drawer { position: absolute; top: 100%; left: 0; right: 0; z-index: 99; display: grid; gap: 2px; padding: var(--spacing-3) var(--spacing-5) var(--spacing-4); background: var(--color-bg-card); border-top: 1px solid var(--color-border-light); box-shadow: 0 10px 20px rgba(0, 0, 0, 0.08); }
  .cm-nav__drawer a { padding: 10px var(--spacing-3); border-radius: var(--radius-md); color: var(--color-text-regular); font-size: var(--font-size-base); }
  .cm-nav__drawer a:hover { background: var(--color-primary-50); color: var(--color-primary-500); }
  .cm-topbar__links { display: none; }
  .cm-nav__name { display: none; }
}
@media (max-width: 640px) {
  .cm-nav__inner, .cm-topbar__inner { width: min(1180px, 100% - 32px); }
  .main { padding-bottom: var(--spacing-10); }
  .cm-footer { padding-top: var(--spacing-8); }
  .cm-footer__grid { grid-template-columns: 1fr; }
}
</style>
