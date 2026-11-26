<template>
  <div class="product-edit">
    <el-card v-loading="loading">
      <el-alert
        v-if="wasRejected"
        type="warning"
        :closable="false"
        show-icon
        title="该闲置曾被驳回，保存修改后需要管理员重新复核，通过之后才会重新上架"
        style="margin-bottom: 16px"
      />
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px" style="max-width: 600px">
        <el-form-item label="闲置名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入闲置名称" />
        </el-form-item>
        <el-form-item label="闲置类别" prop="category">
          <el-select v-model="form.category" placeholder="请选择闲置类别" style="width: 100%">
            <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="成色" prop="productCondition">
          <el-select v-model="form.productCondition" placeholder="请选择成色" style="width: 100%">
            <el-option v-for="c in conditionOptions" :key="c.value" :label="c.label" :value="c.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="售价" prop="price">
          <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="入手价">
          <el-input-number v-model="form.originalPrice" :min="0" :precision="2" :step="1" style="width: 100%" />
        </el-form-item>
        <el-form-item label="交易地点">
          <el-input v-model="form.tradePlace" placeholder="如：一食堂 / 3号宿舍楼楼下" />
        </el-form-item>
        <el-form-item label="可小刀">
          <el-radio-group v-model="form.canBargain">
            <el-radio v-for="b in bargainOptions" :key="b.value" :value="b.value">{{ b.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="物品描述">
          <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请输入物品描述，越详细越好出手" />
        </el-form-item>
        <el-form-item label="物品图片">
          <div class="product-edit__upload">
            <el-upload
              class="product-edit__uploader"
              :show-file-list="false"
              :before-upload="handleBeforeUpload"
              :http-request="handleUpload"
              accept="image/*"
            >
              <img v-if="form.image" :src="form.image" class="product-edit__img" />
              <div v-else class="product-edit__placeholder">
                <el-icon :size="28"><Plus /></el-icon>
                <span>点击上传图片</span>
              </div>
            </el-upload>
            <el-button v-if="form.image" text type="danger" size="small" @click="form.image = ''">移除图片</el-button>
          </div>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">上架</el-radio>
            <el-radio :value="0">下架</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '发布闲置' }}
          </el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getManageProduct, createProduct, updateProduct, uploadImage } from '@/api/product-admin'
import { useUserStore } from '@/stores/user'
import { ROLES, CAMPUS_CATEGORIES, CONDITION_LABELS, CAN_BARGAIN_LABELS, AUDIT_STATUS } from '@/utils/constants'
const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const submitting = ref(false)
// 被驳回过的闲置，改完要管理员复核；正常闲置改完直接生效
const wasRejected = ref(false)

const isEdit = computed(() => !!route.params.id)
// 发布闲置是学生的事；管理员账号直接访问新增页会被拦回列表
const isStudent = computed(() => userStore.user?.role === ROLES.USER)

const form = reactive({
  name: '',
  category: '',
  price: 0,
  description: '',
  image: '',
  productCondition: null,
  originalPrice: '',
  tradePlace: '',
  canBargain: 0,
  status: 1
})

const categoryOptions = CAMPUS_CATEGORIES
const conditionOptions = Object.entries(CONDITION_LABELS).map(([k, v]) => ({ value: Number(k), label: v }))
const bargainOptions = Object.entries(CAN_BARGAIN_LABELS).map(([k, v]) => ({ value: Number(k), label: v }))

const rules = {
  name: [{ required: true, message: '请输入闲置名称', trigger: 'blur' }],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }]
}

function handleBeforeUpload(file) {
  const isImage = file.type.startsWith('image/')
  const isLt2M = file.size / 1024 / 1024 < 2
  if (!isImage) { ElMessage.error('只能上传图片文件'); return false }
  if (!isLt2M) { ElMessage.error('图片大小不能超过 2MB'); return false }
  return true
}

async function handleUpload(options) {
  try {
    const url = await uploadImage(options.file)
    form.image = url
    ElMessage.success('图片上传成功')
  } catch (e) {
    ElMessage.error('图片上传失败')
  }
}

async function fetchProduct() {
  if (!isEdit.value) return
  loading.value = true
  try {
    const data = await getManageProduct(route.params.id)
    // 已售出的闲置不允许编辑：订单里存的是成交时的名称与价格，改了就对不上
    if (data.stock !== 1) {
      ElMessage.warning('该闲置已售出，不能再修改')
      router.replace('/admin/products')
      return
    }
    wasRejected.value = data.auditStatus === AUDIT_STATUS.REJECTED
    Object.assign(form, {
      name: data.name,
      category: data.category || '',
      price: data.price,
      description: data.description || '',
      image: data.image || '',
      productCondition: data.productCondition != null ? data.productCondition : null,
      originalPrice: data.originalPrice != null ? data.originalPrice : '',
      tradePlace: data.tradePlace || '',
      canBargain: data.canBargain || 0,
      status: data.status
    })
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    // 将 reactive 对象转为普通对象，避免序列化问题
    const payload = {
      name: form.name,
      category: form.category,
      price: form.price,
      description: form.description,
      image: form.image,
      productCondition: form.productCondition,
      originalPrice: form.originalPrice || null,
      tradePlace: form.tradePlace || null,
      canBargain: form.canBargain,
      status: form.status
    }
    if (isEdit.value) {
      const updated = await updateProduct(route.params.id, payload)
      if (updated?.auditStatus === AUDIT_STATUS.PENDING) {
        ElMessage.warning('已提交，等待管理员复核后重新上架')
      } else {
        ElMessage.success('修改成功')
      }
    } else {
      await createProduct(payload)
      ElMessage.success('创建成功')
    }
    router.push('/admin/products')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  // 管理员不能发布闲置（新增页无 id），直接弹提示并跳回列表
  if (!isEdit.value && !isStudent.value) {
    ElMessage.warning('管理员账号不能发布闲置')
    router.replace('/admin/products')
    return
  }
  fetchProduct()
})
</script>

<style scoped>
.product-edit {
  max-width: 800px;
}
.product-edit__upload {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}
.product-edit__uploader :deep(.el-upload) {
  border: 2px dashed #ddd;
  border-radius: 10px;
  cursor: pointer;
  transition: all 0.3s;
  overflow: hidden;
}
.product-edit__uploader :deep(.el-upload:hover) {
  border-color: var(--color-primary-500);
}
.product-edit__img {
  width: 140px;
  height: 140px;
  object-fit: cover;
  display: block;
}
.product-edit__placeholder {
  width: 140px;
  height: 140px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #999;
  font-size: 13px;
}
</style>
