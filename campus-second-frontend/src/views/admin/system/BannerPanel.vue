<template>
  <div class="banner-panel">
    <div class="banner-panel__bar">
      <el-button type="primary" :icon="Plus" @click="openCreate">新增轮播图</el-button>
    </div>

    <el-table v-loading="loading" :data="banners" stripe>
      <el-table-column label="图片" width="120">
        <template #default="{ row }">
          <img :src="row.image" class="banner-panel__img" />
        </template>
      </el-table-column>
      <el-table-column prop="title" label="标题" min-width="140" />
      <el-table-column label="跳转链接" min-width="160">
        <template #default="{ row }">
          <span v-if="row.link" class="banner-panel__link">{{ row.link }}</span>
          <span v-else class="banner-panel__muted">—</span>
        </template>
      </el-table-column>
      <el-table-column prop="sort" label="排序" width="80" align="center" />
      <el-table-column label="状态" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small" effect="plain">
            {{ row.status === 1 ? '已上线' : '已下线' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" align="center">
        <template #default="{ row }">
          <div class="banner-panel__ops">
            <el-button text type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button
              text
              :type="row.status === 1 ? 'warning' : 'success'"
              size="small"
              @click="toggleStatus(row)"
            >
              {{ row.status === 1 ? '下线' : '上线' }}
            </el-button>
            <el-popconfirm title="确定删除这张轮播图？" @confirm="handleDelete(row.id)">
              <template #reference>
                <el-button text type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="visible" :title="form.id ? '编辑轮播图' : '新增轮播图'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="图片" prop="image">
          <div class="banner-panel__upload">
            <img v-if="form.image" :src="form.image" class="banner-panel__preview" />
            <div class="banner-panel__upload-main">
              <input
                ref="fileInput"
                type="file"
                accept="image/*"
                class="banner-panel__file"
                @change="handleFile"
              />
              <el-button size="small" :loading="uploading" @click="pickFile">选择图片</el-button>
              <span class="banner-panel__muted">建议 1200×400，单张不超过 2MB</span>
            </div>
          </div>
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" maxlength="50" show-word-limit />
        </el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="form.link" placeholder="可空，例如 /?category=服装" maxlength="255" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" />
          <span class="banner-panel__muted banner-panel__sort-hint">越小越靠前</span>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上线</el-radio>
            <el-radio :value="0">下线</el-radio>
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
import { listBanners, createBanner, updateBanner, deleteBanner } from '@/api/system'
import { uploadImage } from '@/api/product-admin'

const loading = ref(false)
const banners = ref([])
const visible = ref(false)
const saving = ref(false)
const uploading = ref(false)
const formRef = ref(null)
const fileInput = ref(null)
const form = ref({})
const MAX_SIZE = 2 * 1024 * 1024

const rules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  image: [{ required: true, message: '请先上传图片', trigger: 'change' }]
}

async function fetchBanners() {
  loading.value = true
  try {
    banners.value = await listBanners()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.value = { title: '', image: '', link: '', sort: 0, status: 1 }
  visible.value = true
}

function openEdit(row) {
  form.value = {
    id: row.id,
    title: row.title,
    image: row.image,
    link: row.link || '',
    sort: row.sort ?? 0,
    status: row.status
  }
  visible.value = true
}

function pickFile() {
  fileInput.value?.click()
}

async function handleFile(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return

  if (!file.type.startsWith('image/')) {
    ElMessage.warning('只能上传图片')
    return
  }
  if (file.size > MAX_SIZE) {
    ElMessage.warning('图片不能超过 2MB')
    return
  }

  uploading.value = true
  try {
    form.value.image = await uploadImage(file)
    formRef.value?.validateField('image').catch(() => {})
  } finally {
    uploading.value = false
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    const payload = { ...form.value }
    delete payload.id
    if (form.value.id) {
      await updateBanner(form.value.id, payload)
    } else {
      await createBanner(payload)
    }
    ElMessage.success('已保存')
    visible.value = false
    fetchBanners()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  await updateBanner(row.id, {
    title: row.title,
    image: row.image,
    link: row.link,
    sort: row.sort,
    status: row.status === 1 ? 0 : 1
  })
  ElMessage.success(row.status === 1 ? '已下线' : '已上线')
  fetchBanners()
}

async function handleDelete(id) {
  await deleteBanner(id)
  ElMessage.success('已删除')
  fetchBanners()
}

onMounted(fetchBanners)
</script>

<style scoped>
.banner-panel__bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: var(--spacing-4);
}
.banner-panel__img {
  width: 96px;
  height: 40px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.banner-panel__link {
  font-size: var(--font-size-sm);
  word-break: break-all;
}
.banner-panel__muted {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}
.banner-panel__ops {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  white-space: nowrap;
}
.banner-panel__ops :deep(.el-button) {
  margin-left: 0;
  padding: 0 6px;
}
.banner-panel__upload {
  display: flex;
  align-items: center;
  gap: var(--spacing-3);
}
.banner-panel__preview {
  width: 120px;
  height: 48px;
  object-fit: cover;
  border-radius: var(--radius-base);
}
.banner-panel__upload-main {
  display: flex;
  align-items: center;
  gap: var(--spacing-2);
}
.banner-panel__file {
  display: none;
}
.banner-panel__sort-hint {
  margin-left: var(--spacing-2);
}
</style>
