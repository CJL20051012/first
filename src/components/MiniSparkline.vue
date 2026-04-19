<template>
  <svg class="sparkline" viewBox="0 0 120 36" role="img" aria-label="趋势线">
    <path :d="areaPath" :fill="fillColor" opacity="0.18" />
    <path :d="linePath" fill="none" :stroke="strokeColor" stroke-width="3" stroke-linecap="round" />
  </svg>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  values: {
    type: Array,
    default: () => [12, 14, 13, 18, 21, 20, 25]
  },
  color: {
    type: String,
    default: '#2f9d62'
  }
})

const points = computed(() => {
  const nums = props.values.map(Number)
  const max = Math.max(...nums)
  const min = Math.min(...nums)
  const span = max - min || 1
  return nums.map((value, index) => {
    const x = (index / Math.max(nums.length - 1, 1)) * 116 + 2
    const y = 32 - ((value - min) / span) * 28
    return [x, y]
  })
})

const linePath = computed(() => points.value.map(([x, y], index) => `${index ? 'L' : 'M'}${x},${y}`).join(' '))
const areaPath = computed(() => `${linePath.value} L118,36 L2,36 Z`)
const strokeColor = computed(() => props.color)
const fillColor = computed(() => props.color)
</script>

<style scoped>
.sparkline {
  display: block;
  width: 150px;
  height: 44px;
}
</style>
