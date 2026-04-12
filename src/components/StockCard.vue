<template>
  <div class="stock-card card" @click="$emit('click')">
    <div class="stock-name">{{ name }}</div>
    <div class="stock-code">{{ displayCode }}</div>
    <div class="stock-change" :style="{ color: changeColor }">
      <span class="trend-icon">{{ trendIcon }}</span>
      <span class="change-value">{{ changeText }}</span>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatStockSymbol } from '@/utils/format.js'

const props = defineProps({
  name: { type: String, required: true },
  code: { type: String, required: true },
  change: { type: Number, required: true }
})

defineEmits(['click'])

const displayCode = computed(() => formatStockSymbol(props.code))
const changeColor = computed(() => {
  if (props.change > 0) return '#E53935'
  if (props.change < 0) return '#10B981'
  return 'inherit'
})
const trendIcon = computed(() => {
  if (props.change > 0) return '+'
  if (props.change < 0) return '-'
  return ''
})
const changeText = computed(() => {
  const value = Number(props.change).toFixed(2)
  return props.change > 0 ? `+${value}%` : `${value}%`
})
</script>

<style scoped>
.stock-card {
  cursor: pointer;
  min-width: 180px;
}

.stock-card:hover {
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
}

.stock-name {
  font-size: 16px;
  font-weight: 600;
  margin-bottom: 4px;
}

.stock-code {
  font-size: 13px;
  color: var(--color-text-tertiary);
  margin-bottom: 12px;
}

.stock-change {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 18px;
  font-weight: 700;
}
</style>
