<template>
  <el-input
    v-model="keyword"
    :placeholder="placeholder"
    :prefix-icon="Search"
    clearable
    :size="size"
    :style="{ width }"
    @input="onInput"
    @clear="$emit('search', '')"
    @keyup.enter="$emit('search', keyword)"
  />
</template>

<script setup>
import { ref, watch } from 'vue'
import { Search } from '@element-plus/icons-vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  placeholder: { type: String, default: '搜索...' },
  size: { type: String, default: 'default' },
  width: { type: String, default: '300px' },
  debounce: { type: Number, default: 300 }
})

const emit = defineEmits(['update:modelValue', 'search'])

const keyword = ref(props.modelValue)
let timer = null

watch(() => props.modelValue, (val) => { keyword.value = val })

function onInput() {
  emit('update:modelValue', keyword.value)
  clearTimeout(timer)
  timer = setTimeout(() => {
    emit('search', keyword.value)
  }, props.debounce)
}
</script>
