<template>
  <button class="stock-card" type="button" @click="$emit('click')">
    <div class="stock-card__top">
      <div>
        <span class="stock-card__name">{{ name }}</span>
        <span class="stock-card__code">{{ displayCode }}</span>
      </div>
      <span class="stock-card__tag">观察</span>
    </div>
    <div class="stock-card__bottom">
      <span class="stock-card__label">最新涨跌</span>
      <div class="stock-card__change" :style="{ color: changeColor }">
        <span class="stock-card__icon">{{ trendIcon }}</span>
        <span>{{ changeText }}</span>
      </div>
    </div>
  </button>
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
  if (props.change > 0) return '#d93036'
  if (props.change < 0) return '#0f9f6e'
  return '#0f172a'
})
const trendIcon = computed(() => {
  if (props.change > 0) return '↑'
  if (props.change < 0) return '↓'
  return '·'
})
const changeText = computed(() => {
  const value = Number(props.change || 0).toFixed(2)
  return props.change > 0 ? `+${value}%` : `${value}%`
})
</script>

<style scoped>
.stock-card {
  width: 100%;
  padding: 18px;
  outline: 1px solid rgba(220, 227, 235, 0.15);
  border-radius: 4px;
  background: rgba(255, 255, 255, 0.82);
  text-align: left;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.06);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    outline-color 0.2s ease;
}

.stock-card:hover {
  transform: translateY(-3px);
  outline-color: rgba(0, 94, 161, 0.22);
  box-shadow: 0 18px 36px rgba(15, 23, 42, 0.12);
}

.stock-card__top,
.stock-card__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.stock-card__bottom {
  margin-top: 18px;
}

.stock-card__name,
.stock-card__code,
.stock-card__label {
  display: block;
}

.stock-card__name {
  font-size: 1.02rem;
  font-weight: 700;
}

.stock-card__code,
.stock-card__label {
  color: var(--color-text-secondary);
  font-size: 0.84rem;
}

.stock-card__tag {
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(36, 87, 245, 0.1);
  color: var(--color-primary);
  font-size: 0.75rem;
  font-weight: 700;
}

.stock-card__change {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 1.14rem;
  font-weight: 800;
}

.stock-card__icon {
  font-size: 0.86rem;
}
</style>
