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

        <h1 class="cm-panel__title">创建账号</h1>

        <form class="cm-form" novalidate @submit.prevent="onRegister">
          <div class="cm-field">
            <label class="cm-field__label" for="username">用户名<b>*</b></label>
            <input
              id="username"
              v-model="form.username"
              class="cm-input"
              type="text"
              placeholder="同学们怎么称呼你"
              autocomplete="username"
              maxlength="20"
              :class="{ 'is-error': !!errors.username }"
              @input="errors.username = ''"
            />
            <p v-if="errors.username" class="cm-hint is-error">{{ errors.username }}</p>
          </div>

          <div class="cm-field">
            <label class="cm-field__label" for="phone">手机号<b>*</b></label>
            <input
              id="phone"
              v-model="form.phone"
              class="cm-input"
              type="tel"
              placeholder="11 位手机号"
              autocomplete="tel"
              maxlength="11"
              :class="{ 'is-error': !!errors.phone }"
              @input="errors.phone = ''"
            />
            <p v-if="errors.phone" class="cm-hint is-error">{{ errors.phone }}</p>
          </div>

          <div class="cm-field">
            <label class="cm-field__label" for="password">设置密码<b>*</b></label>
            <div class="cm-input-wrap">
              <input
                id="password"
                v-model="form.password"
                class="cm-input"
                :type="showPwd ? 'text' : 'password'"
                placeholder="6-20 位密码"
                autocomplete="new-password"
                :class="{ 'is-error': !!errors.password }"
                @input="onPasswordInput"
              />
              <button type="button" @click="showPwd = !showPwd">{{ showPwd ? '隐藏' : '显示' }}</button>
            </div>
            <div class="cm-meter" :data-level="strength" aria-hidden="true"><i></i><i></i><i></i></div>
            <p class="cm-hint" :class="{ 'is-error': !!errors.password }">
              {{ errors.password || strengthLabel }}
            </p>
          </div>

          <div class="cm-field">
            <label class="cm-field__label" for="password2">确认密码<b>*</b></label>
            <input
              id="password2"
              v-model="form.password2"
              class="cm-input"
              :type="showPwd ? 'text' : 'password'"
              placeholder="请再次输入密码"
              autocomplete="new-password"
              :class="{ 'is-error': !!errors.password2 }"
              @input="errors.password2 = ''"
              @keyup.enter="onRegister"
            />
            <p v-if="errors.password2" class="cm-hint is-error">{{ errors.password2 }}</p>
          </div>

          <button class="cm-btn cm-btn--primary cm-btn--block" type="submit" :disabled="loading">
            {{ loading ? '注册中…' : '注 册' }}
          </button>

          <p class="cm-switch">已经有账号了？<router-link to="/login">直接登录</router-link></p>
        </form>
      </div>

      <p class="cm-foot">&copy; 2026 {{ siteName }} · <router-link to="/">回到市集</router-link></p>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getPublicSettings } from '@/api/site'
import { prefetchRoutes } from '@/router'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const showPwd = ref(false)
const form = reactive({ username: '', phone: '', password: '', password2: '' })
const errors = reactive({ username: '', phone: '', password: '', password2: '' })
const siteName = ref('校园集市')

/** 0 = empty, 1 = weak, 2 = fair, 3 = strong */
const strength = computed(() => {
  const v = form.password
  if (!v) return 0
  let score = 0
  if (v.length >= 8) score++
  if (/[a-zA-Z]/.test(v) && /\d/.test(v)) score++
  if (/[^a-zA-Z0-9]/.test(v) && v.length >= 10) score++
  return Math.max(score, 1)
})
const strengthLabel = computed(() => ['请输入密码', '强度偏弱', '还不错', '很安全'][strength.value])

function onPasswordInput() {
  errors.password = ''
  if (form.password2) {
    errors.password2 = form.password2 === form.password ? '' : '两次输入的密码不一致'
  }
}

async function onRegister() {
  errors.username = /^.{2,20}$/.test(form.username.trim()) ? '' : '用户名长度需在 2-20 个字符之间'
  errors.phone = /^1[3-9]\d{9}$/.test(form.phone) ? '' : '请输入正确的手机号'
  errors.password = /^.{6,20}$/.test(form.password) ? '' : '密码长度需在 6-20 位之间'
  errors.password2 = form.password2 === form.password ? '' : '两次输入的密码不一致'
  if (errors.username || errors.phone || errors.password || errors.password2) return

  loading.value = true
  try {
    const data = await userStore.register({
      username: form.username.trim(),
      password: form.password,
      phone: form.phone
    })
    if (!data?.token) {
      ElMessage.success('注册成功，请登录')
      router.push('/login')
      return
    }
    ElMessage.success('注册成功，已自动登录')
    prefetchRoutes({ immediate: true })
    router.push('/')
  } catch (e) {
    // request.js already toasts the server message, don't double it
    console.warn('register failed', e)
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
