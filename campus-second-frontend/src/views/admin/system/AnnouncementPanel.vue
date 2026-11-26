<template>
  <div class="announcement-panel">
    <div class="announcement-panel__bar">
      <el-button type="primary" :icon="Plus" @click="openCreate">发布公告</el-button>
    </div>

    <el-table v-loading="loading" :data="announcements" stripe>
      <el-table-column label="标题" min-width="180">
        <template #default="{ row }">
          <span>{{ row.title }}</span>
          <el-tag v-if="row.isTop === 1" class="announcement-panel__top" size="small" type="danger" effect="plain">
            置顶
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="内容" min-width="240">
        <template #default="{ row }">
          <span class="announcement-panel__content">{{ row.content }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
            {{ row.status === 1 ? '已发布' : '草稿' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="发布时间" width="150" align="center">
        <template #default="{ row }">{{ formatTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="190" align="center">
        <template #default="{ row }">
          <div class="announcement-panel__ops">
            <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button
              text
              :type="row.status === 1 ? 'warning' : 'success'"
              size="small"
              @click="toggleStatus(row)"
            >
              {{ row.status === 1 ? '撤回' : '发布' }}
            </el-button>
            <el-popconfirm title="确定删除这条公告？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button text type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="5"
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="置顶">
          <el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">发布</el-radio>
            <el-radio :value="0">存草稿</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import {
  listAnnouncements, createAnnouncement, updateAnnouncement, deleteAnnouncement
} from '@/api/system'

const loading = ref(false)
const announcements = ref([])
const visible = ref(false)
const saving = ref(false)
const formRef = ref(null)
const form = ref({})

const rules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
}

function formatTime(time) {
  if (!time) return '—'
  return String(time).replace('T', ' ').slice(0, 16)
}

async function fetchAnnouncements() {
  loading.value = true
  try {
    announcements.value = await listAnnouncements()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = { title: '', content: '', isTop: 0, status: 1 }
  visible.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id,
    title: row.title,
    content: row.content,
    isTop: row.isTop ?? 0,
    status: row.status ?? 1
  }
  visible.value = true
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = { ...form.value }
    delete payload.id
    if (form.value.id) {
      await updateAnnouncement(form.value.id, payload)
    } else {
      await createAnnouncement(payload)
    }
    ElMessage.success('已保存')
    visible.value = false
    fetchAnnouncements()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  await updateAnnouncement(row.id, {
    title: row.title,
    content: row.content,
    isTop: row.isTop,
    status: row.status === 1 ? 0 : 1
  })
  ElMessage.success(row.status === 1 ? '已撤回' : '已发布')
  fetchAnnouncements()
}

async function handleDelete(id) {
  await deleteAnnouncement(id)
  ElMessage.success('已删除')
  fetchAnnouncements()
}

onMounted(fetchAnnouncements)
</script>

<style scoped>
.announcement-panel__bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--spacing-4);
}
.announcement-panel__content {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.announcement-panel__top {
  margin-left: var(--spacing-2);
}
.announcement-panel__ops {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}
.announcement-panel__ops :deep(.el-button) {
  margin-left: 0;
  padding: 0 6px;
}
</style>
