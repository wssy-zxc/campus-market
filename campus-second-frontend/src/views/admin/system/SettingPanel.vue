<template>
  <div class="setting-panel">
    <div class="setting-panel__bar">
      <div class="setting-panel__actions">
        <el-button @click="fetchSettings">刷新</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </div>
    </div>

    <el-form v-loading="loading" label-width="110px" class="setting-panel__form">
      <el-form-item v-for="item in fields" :key="item.key" :label="item.label">
        <el-input
          v-model="form[item.key]"
          :type="item.secret ? 'password' : 'text'"
          :show-password="item.secret"
          :placeholder="item.placeholder"
          :maxlength="item.maxlength || 100"
        />
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listSettings, saveSettings } from '@/api/system'

// 参数名必须和后端 com.campus.market.common.SettingKeys 一致
const fields = [
  { key: 'site_name', label: '站点名称', maxlength: 30 },
  { key: 'site_slogan', label: '站点标语', maxlength: 60 },
  { key: 'service_phone', label: '客服电话', maxlength: 30 },
  { key: 'service_email', label: '客服邮箱', maxlength: 60 },
  {
    key: 'default_password',
    label: '重置默认密码',
    placeholder: '不填则用 123456',
    secret: true,
    maxlength: 30
  }
]

const loading = ref(false)
const saving = ref(false)
const form = ref({})

async function fetchSettings() {
  loading.value = true
  try {
    const list = await listSettings()
    // 接口返回 [{settingKey, settingValue}]，转成 {key: value} 喂给表单
    const map = {}
    fields.forEach(f => { map[f.key] = '' })
    ;(list || []).forEach(s => { map[s.settingKey] = s.settingValue ?? '' })
    form.value = map
  } catch (e) {
    console.warn('加载平台参数失败', e)
  } finally {
    loading.value = false
  }
}

async function submit() {
  saving.value = true
  try {
    // 默认密码留空就不提交，免得把库里的值清成空串
    const payload = {}
    Object.entries(form.value).forEach(([k, v]) => {
      if (k === 'default_password' && !v) return
      payload[k] = v ?? ''
    })
    await saveSettings(payload)
    ElMessage.success('已保存')
    fetchSettings()
  } finally {
    saving.value = false
  }
}

onMounted(fetchSettings)
</script>

<style scoped>
.setting-panel__bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--spacing-4);
}
.setting-panel__actions {
  display: flex;
  gap: var(--spacing-2);
  flex-shrink: 0;
}
.setting-panel__form {
  max-width: 560px;
}
</style>
