<template>
  <div class="page-container compare-view">
    <section class="card company-selector">
      <div class="selector-row">
        <select
          class="company-select"
          :value="compareStore.companyA?.code || ''"
          :disabled="compareStore.optionsLoading || !stockOptions.length"
          @change="onCompanyAChange($event)"
        >
          <option v-for="stock in stockOptions" :key="stock.code" :value="stock.code">
            {{ stock.name }}（{{ formatStockSymbol(stock.code) }}）
          </option>
        </select>

        <button class="swap-btn" type="button" title="交换公司" @click="handleSwap">交换</button>

        <select
          class="company-select"
          :value="compareStore.companyB?.code || ''"
          :disabled="compareStore.optionsLoading || !stockOptions.length"
          @change="onCompanyBChange($event)"
        >
          <option v-for="stock in stockOptions" :key="stock.code" :value="stock.code">
            {{ stock.name }}（{{ formatStockSymbol(stock.code) }}）
          </option>
        </select>
      </div>
    </section>

    <div v-if="compareStore.optionsLoading" class="status-block">正在加载可对比公司...</div>
    <div v-else-if="compareStore.loading" class="status-block">对比数据加载中...</div>
    <div v-else-if="compareStore.error" class="status-block error">{{ compareStore.error }}</div>

    <template
      v-else-if="
        compareStore.companyA &&
        compareStore.companyB &&
        compareStore.companyAData &&
        compareStore.companyBData
      "
    >
      <section class="metrics-section">
        <div class="metrics-columns">
          <div class="metrics-column card">
            <h3>{{ compareStore.companyA.name }}</h3>
            <div v-for="metric in metricDefinitions" :key="`a-${metric.key}`" class="metric-row">
              <span>{{ metric.label }}</span>
              <strong>{{ formatMetricValue(compareStore.companyAData[metric.key], metric.isPercent) }}</strong>
            </div>
          </div>
          <div class="metrics-column card">
            <h3>{{ compareStore.companyB.name }}</h3>
            <div v-for="metric in metricDefinitions" :key="`b-${metric.key}`" class="metric-row">
              <span>{{ metric.label }}</span>
              <strong>{{ formatMetricValue(compareStore.companyBData[metric.key], metric.isPercent) }}</strong>
            </div>
          </div>
        </div>
      </section>

      <section class="card radar-section">
        <h3>五维度对比</h3>
        <ChartWrapper :option="radarOption" height="400px" />
      </section>

      <section class="card ai-section">
        <div class="ai-header">
          <h3>AI 对比分析</h3>
          <button class="ghost-btn" type="button" @click="handleRegenerate">重新生成</button>
        </div>
        <p>{{ compareStore.aiContent || '暂无 AI 对比分析' }}</p>
      </section>
    </template>

    <div v-else class="status-block">暂无可用的对比数据</div>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import ChartWrapper from '@/components/ChartWrapper.vue'
import { useCompareStore } from '@/stores/compare.js'
import { formatNumber, formatPercent, formatStockSymbol } from '@/utils/format.js'

const compareStore = useCompareStore()
const stockOptions = computed(() => compareStore.stockOptions)
const metricDefinitions = [
  { key: 'revenue', label: '营业收入', isPercent: false },
  { key: 'netProfit', label: '净利润', isPercent: false },
  { key: 'roe', label: 'ROE', isPercent: true },
  { key: 'debtRatio', label: '资产负债率', isPercent: true },
  { key: 'yoyRevenue', label: '营收同比增长', isPercent: true },
  { key: 'yoyNetProfit', label: '净利润同比增长', isPercent: true }
]

function formatMetricValue(value, isPercent) {
  if (value == null) {
    return '--'
  }

  return isPercent ? formatPercent(value) : `${formatNumber(value)} 亿元`
}

function onCompanyAChange(event) {
  compareStore.setCompanyA(compareStore.findStockOptionByCode(event.target.value))
  compareStore.fetchCompareData()
}

function onCompanyBChange(event) {
  compareStore.setCompanyB(compareStore.findStockOptionByCode(event.target.value))
  compareStore.fetchCompareData()
}

function handleSwap() {
  compareStore.swapCompanies()
  compareStore.fetchCompareData()
}

function handleRegenerate() {
  compareStore.fetchCompareData()
}

const radarOption = computed(() => {
  const data = compareStore.radarData
  if (!data || !compareStore.companyA || !compareStore.companyB) {
    return {}
  }

  return {
    legend: {
      data: [compareStore.companyA.name, compareStore.companyB.name],
      bottom: 0
    },
    radar: {
      indicator: data.dimensions.map((dimension) => ({ name: dimension, max: 100 }))
    },
    series: [
      {
        type: 'radar',
        data: [
          {
            value: data.companyA,
            name: compareStore.companyA.name,
            areaStyle: { color: 'rgba(45, 106, 255, 0.2)' },
            lineStyle: { color: '#2D6AFF' },
            itemStyle: { color: '#2D6AFF' }
          },
          {
            value: data.companyB,
            name: compareStore.companyB.name,
            areaStyle: { color: 'rgba(255, 140, 66, 0.2)' },
            lineStyle: { color: '#FF8C42' },
            itemStyle: { color: '#FF8C42' }
          }
        ]
      }
    ]
  }
})

onMounted(() => {
  compareStore
    .fetchOptions()
    .then(() => compareStore.fetchCompareData())
    .catch(() => {})
})
</script>

<style scoped>
.compare-view {
  display: grid;
  gap: 24px;
}

.selector-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
}

.company-select {
  min-width: 260px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fff;
}

.swap-btn,
.ghost-btn {
  padding: 10px 16px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
}

.metrics-columns {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}

.metric-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid var(--color-border-light);
}

.ai-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

@media (max-width: 768px) {
  .selector-row {
    flex-direction: column;
  }

  .metrics-columns {
    grid-template-columns: 1fr;
  }
}
</style>
