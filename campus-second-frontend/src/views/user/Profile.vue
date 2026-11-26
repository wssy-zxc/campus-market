<template>
  <div class="profile">
    <AccountTabs />

    <el-card shadow="never" class="profile__card">
      <div class="profile__head">
        <el-avatar :size="72" :src="userStore.user?.avatar || defaultAvatar" />
        <div class="profile__head-info">
          <div class="profile__name">{{ userStore.user?.username }}</div>
          <div class="profile__meta">{{ roleLabel }}<span v-if="userStore.user?.phone"> · {{ userStore.user.phone }}</span></div>
        </div>
        <el-upload
          :show-file-list="false"
          :auto-upload="false"
          accept="image/*"
          :on-change="onAvatarFile"
        >
          <el-button :loading="avatarUploading">更换头像</el-button>
        </el-upload>
      </div>
    </el-card>

    <el-card shadow="never" class="profile__card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="个人资料" name="info">
          <el-form
            ref="infoFormRef"
            :model="infoForm"
            :rules="infoRules"
            label-width="90px"
            class="profile__form"
          >
            <el-form-item label="用户名" prop="username">
              <el-input v-model="infoForm.username" placeholder="2-20 个字符" maxlength="20" />
            </el-form-item>
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="infoForm.phone" placeholder="选填，用于接收订单通知" maxlength="11" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingInfo" @click="submitInfo">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <el-tab-pane label="修改密码" name="password">
          <el-form
            ref="pwdFormRef"
            :model="pwdForm"
            :rules="pwdRules"
            label-width="90px"
            class="profile__form"
          >
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password placeholder="请输入当前密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20 个字符" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password placeholder="再输一次新密码" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingPwd" @click="submitPassword">修改密码</el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AccountTabs from '@/components/AccountTabs.vue'
import { useUserStore } from '@/stores/user'
import { updateProfile, updatePassword, uploadAvatar } from '@/api/user'
import { ROLE_LABELS } from '@/utils/constants'

const router = useRouter()
const userStore = useUserStore()
const defaultAvatar = '/default-avatar.svg'

const activeTab = ref('info')
const roleLabel = computed(() => ROLE_LABELS[userStore.user?.role] || '学生')

// ---- 个人资料 ----
const infoFormRef = ref(null)
const savingInfo = ref(false)
const infoForm = reactive({ username: '', phone: '' })

const infoRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 2, max: 20, message: '用户名长度 2-20 个字符', trigger: 'blur' }
  ],
  phone: [
    { pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

async function submitInfo() {
  const valid = await infoFormRef.value.validate().catch(() => false)
  if (!valid) return

  savingInfo.value = true
  try {
    const info = await updateProfile({
      username: infoForm.username.trim(),
      phone: infoForm.phone.trim()
    })
    userStore.updateUser(info)
    ElMessage.success('资料已更新')
  } finally {
    savingInfo.value = false
  }
}

// ---- 修改密码 ----
const pwdFormRef = ref(null)
const savingPwd = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度 6-20 个字符', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再输入一次新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== pwdForm.newPassword) {
          callback(new Error('两次输入的新密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

async function submitPassword() {
  const valid = await pwdFormRef.value.validate().catch(() => false)
  if (!valid) return

  savingPwd.value = true
  try {
    await updatePassword({
      oldPassword: pwdForm.oldPassword,
      newPassword: pwdForm.newPassword
    })
    // 改完密码让用户重新登录一次，别让旧会话继续挂着
    ElMessage.success('密码已修改，请用新密码重新登录')
    userStore.logout()
    router.push('/login')
  } finally {
    savingPwd.value = false
  }
}

// ---- 头像 ----
const avatarUploading = ref(false)

async function onAvatarFile(file) {
  avatarUploading.value = true
  try {
    const fd = new FormData()
    fd.append('file', file.raw)
    const path = await uploadAvatar(fd)
    userStore.updateUser({ avatar: path })
    ElMessage.success('头像已更新')
  } finally {
    avatarUploading.value = false
  }
}

onMounted(() => {
  infoForm.username = userStore.user?.username || ''
  infoForm.phone = userStore.user?.phone || ''
})
</script>

<style scoped>
.profile {
  max-width: 1080px;
  margin: 0 auto;
  padding: 24px;
}
.profile__card {
  border-radius: 14px;
  margin-bottom: 16px;
  border: none;
}
.profile__head {
  display: flex;
  align-items: center;
  gap: 18px;
}
.profile__head-info {
  flex: 1;
}
.profile__name {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}
.profile__meta {
  font-size: 13px;
  color: #999;
  margin-top: 4px;
}
.profile__form {
  max-width: 460px;
  padding-top: 8px;
}
</style>
