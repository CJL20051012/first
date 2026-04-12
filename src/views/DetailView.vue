<template>
  <div class="page-container detail-view">
    <div v-if="stockStore.detailLoading && !stockStore.currentStock" class="status-block">正在加载股票详情...</div>
    <div v-else-if="stockStore.detailError && !stockStore.currentStock" class="status-block error detail-status">{{ stockStore.detailError }}</div>
    <div v-else class="multi-column detail-layout">
      <StockSummaryPanel
        :stock="stockStore.currentStock"
        :stock-code="stockSymbol"
        :years="years"
        :selected-year="stockStore.selectedYear"
        :gross-margin="currentFinancial ? formatPercent(currentFinancial.grossMargin) : '--'"
        :net-profit="currentFinancial ? `${formatNumber(currentFinancial.netProfit)} 亿元` : '--'"
        :roe="currentFinancial ? formatPercent(currentFinancial.roe) : '--'"
        @select-year="handleYearClick"
      />

      <div class="content-column">
        <section class="card stock-header">
          <div>
            <h1>{{ stockStore.currentStock?.name || '加载中' }}</h1>
            <p>{{ stockSymbol }}</p>
          </div>
          <div class="action-row">
            <button class="primary-btn" type="button" @click="handleAddToCompare">加入对比</button>
            <button class="ghost-btn" type="button" @click="exportReport">导出报告</button>
            <button class="ghost-btn star-btn" type="button" @click="toggleFavorite">
              {{ isFavorited ? '已收藏' : '收藏' }}
            </button>
          </div>
        </section>

        <p v-if="favoriteFeedback" class="favorite-feedback">{{ favoriteFeedback }}</p>

        <FinancialTrendPanel
          :tabs="tabs"
          :selected-tab="stockStore.selectedTab"
          :loading="stockStore.trendLoading"
          :error="stockStore.trendError"
          :has-data="hasFinancialData"
          :option="chartOption"
          @select-tab="handleTabClick"
        />

        <AIPanel :content="aiContent" :loading="aiLoading" :error="aiError" @regenerate="handleRegenerate" />

        <FinancialTablePanel
          :financial="currentFinancial"
          :rows="tableRows"
          :loading="stockStore.trendLoading"
          :error="stockStore.trendError"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AIPanel from '@/components/AIPanel.vue'
import FinancialTablePanel from '@/components/FinancialTablePanel.vue'
import FinancialTrendPanel from '@/components/FinancialTrendPanel.vue'
import StockSummaryPanel from '@/components/StockSummaryPanel.vue'
import { useStockDetail } from '@/composables/useStockDetail.js'
import { useStockStore } from '@/stores/stock.js'
import { formatNumber, formatPercent, formatStockSymbol } from '@/utils/format.js'

const route = useRoute()
const router = useRouter()
const stockStore = useStockStore()
const stockCode = computed(() => String(route.params.code || ''))
const stockSymbol = computed(() => formatStockSymbol(stockCode.value))
const {
  aiContent,
  aiLoading,
  aiError,
  currentFinancial,
  favoriteFeedback,
  isFavorited,
  loadDetail,
  toggleFavorite,
  exportReport,
  fetchAI
} = useStockDetail(stockCode)

const fallbackYears = [2019, 2020, 2021, 2022, 2023, 2024]
const tabs = [
  { key: 'profitability', label: '盈利能力' },
  { key: 'solvency', label: '偿债能力' },
  { key: 'operation', label: '运营能力' },
  { key: 'cashflow', label: '现金流' }
]

const years = computed(() => {
  if (stockStore.financialTrend.length > 0) {
    return stockStore.financialTrend.map((item) => item.year)
  }
  return fallbackYears
})
const hasFinancialData = computed(() => stockStore.financialTrend.length > 0)
const chartOption = computed(() => {
  if (!hasFinancialData.value) {
    return {}
  }

  return {
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['营业收入（亿元）', '净利润（亿元）'],
      bottom: 0
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '12%',
      top: '8%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      data: stockStore.financialTrend.map((item) => String(item.year)),
      boundaryGap: false
    },
    yAxis: {
      type: 'value'
    },
    series: [
      {
        name: '营业收入（亿元）',
        type: 'line',
        smooth: true,
        data: stockStore.financialTrend.map((item) => item.revenue),
        itemStyle: { color: '#2D6AFF' },
        lineStyle: { color: '#2D6AFF', width: 2 }
      },
      {
        name: '净利润（亿元）',
        type: 'line',
        smooth: true,
        data: stockStore.financialTrend.map((item) => item.netProfit),
        itemStyle: { color: '#10B981' },
        lineStyle: { color: '#10B981', width: 2 }
      }
    ]
  }
})

const tableRows = computed(() => {
  if (!currentFinancial.value) {
    return []
  }

  return [
    { label: '营业收入', value: `${formatNumber(currentFinancial.value.revenue)} 亿元` },
    { label: '净利润', value: `${formatNumber(currentFinancial.value.netProfit)} 亿元` },
    { label: '毛利率', value: formatPercent(currentFinancial.value.grossMargin) },
    { label: 'ROE', value: formatPercent(currentFinancial.value.roe) },
    { label: '资产负债率', value: formatPercent(currentFinancial.value.debtRatio) },
    { label: '经营性现金流', value: `${formatNumber(currentFinancial.value.operatingCashFlow)} 亿元` },
    { label: '营收同比增长', value: formatPercent(currentFinancial.value.yoyRevenue) },
    { label: '净利润同比增长', value: formatPercent(currentFinancial.value.yoyNetProfit) }
  ]
})

function handleYearClick(year) {
  stockStore.setYear(year)
}

function handleTabClick(tab) {
  stockStore.setTab(tab)
}

async function handleAddToCompare() {
  const { useCompareStore } = await import('@/stores/compare.js')
  const compareStore = useCompareStore()
  compareStore.setCompanyA({
    name: stockStore.currentStock?.name || stockCode.value,
    code: stockCode.value
  })
  router.push('/compare')
}

function handleRegenerate() {
  if (stockStore.currentStock) {
    fetchAI(stockCode.value, stockStore.selectedYear)
  }
}

watch(
  stockCode,
  (code) => {
    if (code) {
      loadDetail(code)
    }
  },
  { immediate: true }
)

watch(
  () => stockStore.selectedYear,
  (year, previousYear) => {
    if (!stockStore.currentStock || year === previousYear) {
      return
    }

    fetchAI(stockCode.value, year)
  }
)
</script>

<style scoped>
.detail-layout {
  align-items: flex-start;
}

.content-column {
  flex: 1;
  display: grid;
  gap: 16px;
}

.stock-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.stock-header h1 {
  margin-bottom: 4px;
}

.stock-header p,
.favorite-feedback {
  color: var(--color-text-secondary);
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.primary-btn,
.ghost-btn {
  padding: 10px 16px;
  border-radius: 8px;
}

.primary-btn {
  background: var(--color-primary);
  color: #fff;
}

.ghost-btn {
  border: 1px solid var(--color-border);
}

@media (max-width: 768px) {
  .stock-header {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
