<template>
  <div class="cm-auth">
    <div>
      <div class="cm-panel">
        <router-link to="/" class="cm-brand">
          <span class="cm-brand__mark">
            <img src="/logo.png" alt="校园集市" />
          </span>
          <span class="cm-brand__text"><b>{{ siteName }}</b><i>CAMPUS MARKET</i></span>
        </router-link>

        <h1 class="cm-panel__title">欢迎回来</h1>

        <form class="cm-form" novalidate @submit.prevent="onLogin">
          <div class="cm-field">
            <label class="cm-field__label" for="username">用户名<b>*</b></label>
            <input
              id="username"
              v-model="form.username"
              class="cm-input"
              type="text"
              placeholder="请输入用户名"
              autocomplete="username"
              :class="{ 'is-error': !!errors.username }"
              @input="errors.username = ''"
            />
            <p v-if="errors.username" class="cm-hint is-error">{{ errors.username }}</p>
          </div>

          <div class="cm-field">
            <label class="cm-field__label" for="password">密码<b>*</b></label>
            <div class="cm-input-wrap">
              <input
                id="password"
                v-model="form.password"
                class="cm-input"
                :type="showPwd ? 'text' : 'password'"
                placeholder="请输入密码"
                autocomplete="current-password"
                :class="{ 'is-error': !!errors.password }"
                @input="errors.password = ''"
                @keyup.enter="onLogin"
              />
              <button type="button" @click="showPwd = !showPwd">{{ showPwd ? '隐藏' : '显示' }}</button>
            </div>
            <p v-if="errors.password" class="cm-hint is-error">{{ errors.password }}</p>
          </div>

          <button class="cm-btn cm-btn--primary cm-btn--block" type="submit" :disabled="loading">
            {{ loading ? '登录中…' : '登 录' }}
          </button>

          <p class="cm-switch">还没有账号？<router-link to="/register">立即注册</router-link></p>
        </form>
      </div>

      <p class="cm-foot">&copy; 2026 {{ siteName }} · <router-link to="/">回到市集</router-link></p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'

import { useUserStore } from '@/stores/user'
import { isAdmin, adminHome } from '@/utils/constants'
import { getPublicSettings } from '@/api/site'
import { prefetchRoutes } from '@/router'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)
const showPwd = ref(false)
const form = reactive({ username: '', password: '' })
const errors = reactive({ username: '', password: '' })
const siteName = ref('校园集市')

/** where to land after login: students browse the market, admins go straight to the console */
function landingPage() {
  const role = userStore.user?.role
  return isAdmin(role) ? adminHome(role) : '/'
}

async function onLogin() {
  errors.username = form.username.trim() ? '' : '请输入用户名'
  errors.password = form.password ? '' : '请输入密码'
  if (errors.username || errors.password) return

  loading.value = true
  try {
    await userStore.login({ username: form.username.trim(), password: form.password })
    prefetchRoutes({ immediate: true })
    router.push(route.query.redirect || landingPage())
  } catch (e) {
    // request.js already toasts the server message, don't double it
    console.warn('login failed', e)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    const data = await getPublicSettings()
    siteName.value = data.site_name || '校园集市'
  } catch (e) {
    console.warn('load site settings failed', e)
  }
})
</script>
