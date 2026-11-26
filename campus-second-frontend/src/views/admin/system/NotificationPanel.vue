<template>
  <div class="notification-panel">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" class="notification-panel__form">
      <!-- admin can only send system messages; order notices are pushed by the backend -->
      <el-form-item label="消息类型">
        <span class="notification-panel__type">系统消息</span>
      </el-form-item>
      <el-form-item label="接收人">
        <el-select
          v-model="form.userId"
          clearable
          filterable
          remote
          reserve-keyword
          placeholder="输入买家用户名搜索，留空发全体买家"
          :remote-method="searchBuyers"
          :loading="searching"
          style="width: 360px"
        >
          <el-option
            v-for="u in buyerOptions"
            :key="u.id"
            :label="`${u.username}（ID: ${u.id}）`"
            :value="u.id"
          />
        </el-select>
        <span class="notification-panel__hint">留空表示发给全部买家</span>
      </el-form-item>
      <el-form-item label="标题" prop="title">
        <el-input v-model="form.title" maxlength="100" show-word-limit placeholder="消息标题" />
      </el-form-item>
      <el-form-item label="内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="消息正文"
        />
      </el-form-item>
      <el-form-item label="跳转链接">
        <el-input v-model="form.link" maxlength="255" placeholder="站内路径，例如 /orders" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="sending" @click="submit">发送</el-button>
        <el-button @click="reset">重置</el-button>
      </el-form-item>
    </el-form>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { broadcastNotification } from '@/api/system'
import { listUsers } from '@/api/admin-user'

const sending = ref(false)
const searching = ref(false)
const formRef = ref(null)
const form = ref(defaultForm())
const buyerOptions = ref([])

const rules = {
  title: [{ required: true, message: '请输入消息标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入消息内容', trigger: 'blur' }]
}

function defaultForm() {
  return { type: 2, userId: undefined, title: '', content: '', link: '' }
}

function reset() {
  form.value = defaultForm()
  buyerOptions.value = []
  formRef.value?.clearValidate()
}

async function searchBuyers(keyword) {
  if (!keyword || keyword.length < 1) {
    buyerOptions.value = []
    return
  }
  searching.value = true
  try {
    const res = await listUsers({ role: 0, keyword, page: 1, size: 20 })
    buyerOptions.value = res.list || []
  } catch (e) {
    buyerOptions.value = []
  } finally {
    searching.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  sending.value = true
  try {
    const payload = { ...form.value }
    if (!payload.userId) delete payload.userId
    if (!payload.link) delete payload.link
    const data = await broadcastNotification(payload)
    ElMessage.success(`已发送给 ${data.count} 位买家`)
    reset()
  } finally {
    sending.value = false
  }
}
</script>

<style scoped>
.notification-panel__form {
  max-width: 620px;
}
.notification-panel__hint {
  margin-left: var(--spacing-3);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.notification-panel__type {
  color: var(--color-text-secondary);
}
</style>
