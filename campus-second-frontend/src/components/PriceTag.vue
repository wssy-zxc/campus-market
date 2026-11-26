<template>
  <span class="price-tag" :class="`price-tag--${size}`">
    ¥{{ formattedPrice }}
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  price: { type: Number, default: 0 },
  size: { type: String, default: 'base' } // sm / base / lg / xl
})

const formattedPrice = computed(() => {
  return Number(props.price || 0).toFixed(2)
})
</script>

<style scoped>
.price-tag {
  color: var(--color-error-500);
  font-weight: var(--font-weight-semibold);
}
.price-tag--sm { font-size: var(--font-size-sm); }
.price-tag--base { font-size: var(--font-size-base); }
.price-tag--lg { font-size: var(--font-size-lg); }
.price-tag--xl { font-size: var(--font-size-2xl); }
</style>
