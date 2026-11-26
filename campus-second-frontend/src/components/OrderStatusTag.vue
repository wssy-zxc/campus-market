<template>
  <el-tag :type="statusInfo.type" size="small">
    {{ statusInfo.label }}
  </el-tag>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS_MAP } from '@/utils/constants'

const props = defineProps({
  status: { type: Number, required: true }
})

const statusInfo = computed(() =>
  ORDER_STATUS_MAP[props.status] || { label: '未知', type: 'info' }
)
</script>
