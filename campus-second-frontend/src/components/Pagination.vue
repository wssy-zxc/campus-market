<template>
  <el-pagination
    :current-page="page"
    :page-size="size"
    :total="total"
    :page-sizes="[10, 20, 50]"
    layout="total, prev, pager, next, sizes"
    @current-change="$emit('change', $event)"
    @size-change="$emit('size-change', $event)"
  />
</template>

<script setup>
defineProps({
  page: { type: Number, default: 1 },
  size: { type: Number, default: 10 },
  total: { type: Number, default: 0 }
})
defineEmits(['change', 'size-change'])
</script>
