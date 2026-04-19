<template>
  <section class="grid grid-cols-1 gap-6 lg:grid-cols-3">
    <div class="bg-white p-8 rounded-xl border-l-4 border-primary shadow-sm lg:col-span-2">
      <div class="mb-6 flex items-center space-x-2">
        <Sparkles class="h-5 w-5 text-primary" />
        <h2 class="font-headline text-sm font-bold uppercase tracking-widest text-primary">
          AI 情报速览
        </h2>
      </div>
      <div class="space-y-6">
        <RouterLink
          v-for="item in intelligence"
          :key="`${item.time}-${item.type}-${item.to}`"
          class="flex items-start space-x-4 rounded-lg transition-colors hover:bg-surface-container-low"
          :to="item.to"
        >
          <div class="h-full w-1 self-stretch rounded-full bg-surface-container-high"></div>
          <div>
            <div class="mb-1 text-xs font-bold uppercase tracking-wider text-secondary">
              {{ item.time }} · {{ item.type }}
            </div>
            <p class="text-sm font-medium leading-relaxed text-slate-700">
              {{ item.text }}
            </p>
          </div>
        </RouterLink>
      </div>
    </div>

    <div class="bg-surface-container-low p-8 rounded-xl border border-outline-variant/10 shadow-sm">
      <div class="mb-6 flex items-center justify-between gap-3">
        <h2 class="font-headline text-sm font-bold uppercase tracking-widest">今日热门板块</h2>
        <span v-if="isLoading" class="text-[0.625rem] uppercase tracking-wider text-secondary">
          更新中
        </span>
      </div>
      <div class="space-y-4">
        <RouterLink
          v-for="sector in sectors"
          :key="sector.sectorName"
          class="group flex cursor-pointer items-center justify-between rounded p-1 transition-colors hover:bg-white/50"
          :to="`/search?q=${encodeURIComponent(sector.sectorName)}`"
        >
          <div>
            <div class="text-sm font-bold">{{ sector.sectorName }}</div>
            <div class="text-[0.625rem] text-secondary">
              成交额 {{ formatTurnoverAmount(sector.turnoverAmount) }}
            </div>
          </div>
          <span :class="['text-sm font-bold', changeClass(sector.changePercent)]">
            {{ formatChangePercent(sector.changePercent) }}
          </span>
        </RouterLink>
      </div>
    </div>
  </section>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Sparkles } from 'lucide-vue-next'
import { getAISignals } from '@/api/ai.js'
import { fallbackHotSectors, getHotSectors } from '@/api/market.js'

const fallbackIntelligence = [
  {
    time: '09:42',
    type: 'AI Earnings Read',
    text: 'High-score names are highlighted here and linked to the stock detail page.',
    to: '/stock/688012'
  },
  {
    time: '09:15',
    type: 'Sector Signal',
    text: 'Active sectors are linked to search results so related names can be reviewed quickly.',
    to: '/search?q=300760'
  }
]

const intelligence = ref(fallbackIntelligence)
const sectors = ref(fallbackHotSectors.map(normalizeSector))
const isLoading = ref(true)

onMounted(async () => {
  try {
    const [sectorsResult, signalsResult] = await Promise.allSettled([
      getHotSectors(5),
      getAISignals(4)
    ])

    if (
      sectorsResult.status === 'fulfilled' &&
      Array.isArray(sectorsResult.value) &&
      sectorsResult.value.length
    ) {
      sectors.value = sectorsResult.value.map(normalizeSector)
    } else {
      sectors.value = fallbackHotSectors.map(normalizeSector)
    }

    if (
      signalsResult.status === 'fulfilled' &&
      Array.isArray(signalsResult.value) &&
      signalsResult.value.length
    ) {
      intelligence.value = signalsResult.value
    } else {
      intelligence.value = fallbackIntelligence
    }
  } finally {
    isLoading.value = false
  }
})

function normalizeSector(sector) {
  return {
    sectorName: String(sector?.sectorName || '').trim(),
    changePercent: toNullableNumber(sector?.changePercent),
    turnoverAmount: toNullableNumber(sector?.turnoverAmount),
    leadingStock: String(sector?.leadingStock || '').trim(),
    stockCount: toNullableNumber(sector?.stockCount)
  }
}

function toNullableNumber(value) {
  if (value === null || value === undefined || value === '') {
    return null
  }

  const number = Number(value)
  return Number.isFinite(number) ? number : null
}

function formatChangePercent(value) {
  if (value === null) {
    return '--'
  }

  const sign = value > 0 ? '+' : ''
  return `${sign}${value.toFixed(2)}%`
}

function formatTurnoverAmount(value) {
  if (value === null) {
    return '--'
  }

  return `${new Intl.NumberFormat('zh-CN', {
    minimumFractionDigits: 1,
    maximumFractionDigits: 1
  }).format(value)} 亿`
}

function changeClass(value) {
  if (value === null) {
    return 'text-secondary'
  }

  return value >= 0 ? 'text-green-600' : 'text-tertiary'
}
</script>
