<template>
  <div class="bg-surface-container-low border-b border-outline-variant/15 py-2 overflow-x-auto whitespace-nowrap px-8">
    <div class="max-w-[1920px] mx-auto flex space-x-12 text-[0.6875rem] font-bold tracking-wider uppercase text-secondary">
      <div v-for="idx in displayIndices" :key="idx.code" class="flex items-center space-x-2">
        <span>{{ idx.name }}</span>
        <span :class="changeClass(idx.changePercent)">
          {{ formatPoint(idx.point) }} {{ formatChange(idx.changePercent) }}
        </span>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { fallbackMarketIndices, getMarketIndices } from '@/api/market.js'

const indexLabels = {
  '000001': '上证指数 SHANGHAI',
  '399001': '深证成指 SHENZHEN',
  '399006': '创业板指 CHINEXT',
  '000688': '科创50 STAR 50',
  HSI: '恒生指数 HANG SENG'
}

const marketIndices = ref([])
const fallbackIndices = fallbackMarketIndices.map(normalizeIndex)

const displayIndices = computed(() => {
  if (!marketIndices.value.length) {
    return fallbackIndices
  }

  const latestByCode = new Map(marketIndices.value.map((item) => [item.code, item]))
  return fallbackIndices.map((fallback) => normalizeIndex({
    ...fallback,
    ...(latestByCode.get(fallback.code) || {})
  }))
})

onMounted(async () => {
  try {
    const records = await getMarketIndices()
    if (Array.isArray(records) && records.length) {
      marketIndices.value = records.map(normalizeIndex)
    }
  } catch (error) {
    marketIndices.value = []
  }
})

function normalizeIndex(index) {
  const code = String(index?.code || '').trim()
  return {
    code,
    name: indexLabels[code] || index?.name || code,
    point: toNullableNumber(index?.point),
    changePercent: toNullableNumber(index?.changePercent)
  }
}

function toNullableNumber(value) {
  if (value === null || value === undefined || value === '') {
    return null
  }

  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function formatPoint(value) {
  if (value === null) {
    return '--'
  }

  return new Intl.NumberFormat('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2
  }).format(value)
}

function formatChange(value) {
  if (value === null) {
    return '--'
  }

  const sign = value > 0 ? '+' : ''
  return `${sign}${value.toFixed(2)}%`
}

function changeClass(value) {
  if (value === null) {
    return 'text-secondary'
  }
  return value >= 0 ? 'text-green-600' : 'text-tertiary'
}
</script>
