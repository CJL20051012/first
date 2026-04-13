<template>
  <div class="page-container page-shell compare-view">
    <section class="page-hero compare-hero">
      <div class="page-hero__content compare-hero__copy">
        <span class="pill-badge">双股对比工作台</span>
        <h1>把两家公司放到同一张桌面上，看差距、看结构、看结论。</h1>
        <p>
          选择两只 A 股股票后，我们会同步展示核心财务指标、五维雷达图和“谁更强 / 为什么 /
          适合什么场景”的三段式结论。
        </p>
        <div class="info-strip">
          <span class="info-chip"><strong>{{ stockOptions.length }}</strong> 只可选股票</span>
          <span class="info-chip"><strong>{{ compareStore.selectedYear }}</strong> 对比年度</span>
          <span class="info-chip"><strong>模板解读</strong> 输出结论而不是只给数字</span>
        </div>
      </div>

      <div class="page-hero__aside compare-selector card">
        <div class="selector-grid">
          <label class="selector-field">
            <span>公司 A</span>
            <select
              class="surface-select"
              :value="compareStore.companyA?.code || ''"
              :disabled="compareStore.optionsLoading || !stockOptions.length"
              @change="onCompanyAChange($event)"
            >
              <option v-for="stock in stockOptions" :key="stock.code" :value="stock.code">
                {{ stock.name }}（{{ formatStockSymbol(stock.code) }}）
              </option>
            </select>
          </label>

          <button class="ghost-btn swap-btn" type="button" title="交换公司" @click="handleSwap">交换</button>

          <label class="selector-field">
            <span>公司 B</span>
            <select
              class="surface-select"
              :value="compareStore.companyB?.code || ''"
              :disabled="compareStore.optionsLoading || !stockOptions.length"
              @change="onCompanyBChange($event)"
            >
              <option v-for="stock in stockOptions" :key="stock.code" :value="stock.code">
                {{ stock.name }}（{{ formatStockSymbol(stock.code) }}）
              </option>
            </select>
          </label>
        </div>

        <div class="selector-grid selector-grid--secondary">
          <label class="selector-field">
            <span>对比年度</span>
            <select
              class="surface-select"
              :value="compareStore.selectedYear"
              @change="onYearChange($event)"
            >
              <option v-for="year in compareStore.yearOptions" :key="year" :value="year">{{ year }} 年</option>
            </select>
          </label>
        </div>

        <div class="selector-actions">
          <span class="selector-tip">仅支持 A 股 6 位代码，股票列表来自后端真实基础数据表。</span>
          <button class="primary-btn" type="button" :disabled="!canCompare" @click="handleRegenerate">
            生成对比结论
          </button>
        </div>
      </div>
    </section>

    <p v-if="canCompare" class="feedback-banner">
      当前对比：{{ compareStore.companyA?.name }} 与 {{ compareStore.companyB?.name }}，对比口径为
      {{ compareStore.selectedYear }} 年。
    </p>

    <div v-if="compareStore.optionsLoading" class="status-block">正在加载可对比公司列表...</div>
    <div v-else-if="compareStore.loading" class="status-block">正在生成对比数据...</div>
    <div v-else-if="compareStore.error" class="status-block error">{{ compareStore.error }}</div>
    <div v-else-if="!canCompare" class="empty-state-card">
      <strong>还没开始对比</strong>
      <p>先选择两家公司，我们会把核心指标、雷达图和文字结论一次性排好。</p>
    </div>

    <template v-else-if="compareStore.companyAData && compareStore.companyBData">
      <section class="overview-grid">
        <article class="company-overview card interactive-card">
          <span class="pill-badge">公司 A</span>
          <h2>{{ compareStore.companyA.name }}</h2>
          <p>{{ formatStockSymbol(compareStore.companyA.code) }}</p>
          <div class="overview-metrics">
            <div>
              <span>营业收入</span>
              <strong>{{ formatMetricValue(compareStore.companyAData.revenue) }}</strong>
            </div>
            <div>
              <span>净利润</span>
              <strong>{{ formatMetricValue(compareStore.companyAData.netProfit) }}</strong>
            </div>
            <div>
              <span>ROE</span>
              <strong>{{ formatMetricValue(compareStore.companyAData.roe, true) }}</strong>
            </div>
          </div>
        </article>

        <article class="company-overview card company-overview--accent interactive-card">
          <span class="pill-badge">公司 B</span>
          <h2>{{ compareStore.companyB.name }}</h2>
          <p>{{ formatStockSymbol(compareStore.companyB.code) }}</p>
          <div class="overview-metrics">
            <div>
              <span>营业收入</span>
              <strong>{{ formatMetricValue(compareStore.companyBData.revenue) }}</strong>
            </div>
            <div>
              <span>净利润</span>
              <strong>{{ formatMetricValue(compareStore.companyBData.netProfit) }}</strong>
            </div>
            <div>
              <span>ROE</span>
              <strong>{{ formatMetricValue(compareStore.companyBData.roe, true) }}</strong>
            </div>
          </div>
        </article>
      </section>

      <section class="card metric-board">
        <div class="section-header">
          <div>
            <h2 class="section-title">核心指标拆解</h2>
            <p class="section-subtitle">用相同口径横向观察盈利、增长和杠杆结构，并给出优劣标记。</p>
          </div>
        </div>

        <div class="metric-table">
          <div class="metric-table__head">指标</div>
          <div class="metric-table__head">{{ compareStore.companyA.name }}</div>
          <div class="metric-table__head">{{ compareStore.companyB.name }}</div>
          <div class="metric-table__head">结论</div>

          <template v-for="metric in metricDefinitions" :key="metric.key">
            <div class="metric-table__cell metric-table__label">{{ metric.label }}</div>
            <div class="metric-table__cell">{{ formatMetricValue(compareStore.companyAData[metric.key], metric.isPercent) }}</div>
            <div class="metric-table__cell">{{ formatMetricValue(compareStore.companyBData[metric.key], metric.isPercent) }}</div>
            <div class="metric-table__cell metric-advantage">
              <strong>{{ compareMetric(metric).winner }}</strong>
              <span>{{ compareMetric(metric).delta }}</span>
            </div>
          </template>
        </div>
      </section>

      <section class="compare-grid">
        <section class="card radar-section">
          <div class="section-header">
            <div>
              <h2 class="section-title">五维雷达图</h2>
              <p class="section-subtitle">从盈利、偿债、运营、成长和现金流角度看综合表现。</p>
            </div>
          </div>
          <ChartWrapper :option="radarOption" height="420px" />
        </section>

        <section class="card ai-section">
          <div class="ai-header">
            <div>
              <h2 class="section-title">AI 对比结论</h2>
              <p class="section-subtitle">按“谁更强 / 为什么 / 适合什么场景”拆成三段式展示。</p>
            </div>
            <button class="ghost-btn" type="button" @click="handleRegenerate">重新生成</button>
          </div>
          <div v-if="compareStore.aiSections.full" class="ai-grid">
            <article class="ai-card">
              <h3>谁更强</h3>
              <p>{{ compareStore.aiSections.winner || compareStore.aiSections.full }}</p>
            </article>
            <article class="ai-card">
              <h3>为什么</h3>
              <p>{{ compareStore.aiSections.reason || compareStore.aiSections.full }}</p>
            </article>
            <article class="ai-card">
              <h3>适合什么场景</h3>
              <p>{{ compareStore.aiSections.scenario || compareStore.aiSections.full }}</p>
            </article>
          </div>
          <p v-else class="status-block">暂无 AI 对比解读</p>
        </section>
      </section>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import ChartWrapper from '@/components/ChartWrapper.vue'
import { useCompareStore } from '@/stores/compare.js'
import { formatCompactNumber, formatPercent, formatStockSymbol } from '@/utils/format.js'

const compareStore = useCompareStore()
const stockOptions = computed(() => compareStore.stockOptions)
const canCompare = computed(() => Boolean(compareStore.companyA && compareStore.companyB))
const metricDefinitions = [
  { key: 'revenue', label: '营业收入', isPercent: false, preferHigher: true },
  { key: 'netProfit', label: '净利润', isPercent: false, preferHigher: true },
  { key: 'roe', label: 'ROE', isPercent: true, preferHigher: true },
  { key: 'debtRatio', label: '资产负债率', isPercent: true, preferHigher: false },
  { key: 'yoyRevenue', label: '营收同比增长', isPercent: true, preferHigher: true },
  { key: 'yoyNetProfit', label: '净利润同比增长', isPercent: true, preferHigher: true }
]

function formatMetricValue(value, isPercent = false) {
  if (value == null) {
    return '--'
  }

  return isPercent ? formatPercent(value) : `${formatCompactNumber(value)} 亿元`
}

function compareMetric(metric) {
  const valueA = Number(compareStore.companyAData?.[metric.key] || 0)
  const valueB = Number(compareStore.companyBData?.[metric.key] || 0)
  const delta = Math.abs(valueA - valueB)
  const aBetter = metric.preferHigher ? valueA >= valueB : valueA <= valueB

  return {
    winner: aBetter ? `${compareStore.companyA.name} 更优` : `${compareStore.companyB.name} 更优`,
    delta: metric.isPercent ? `差值 ${formatPercent(delta)}` : `差值 ${formatCompactNumber(delta)} 亿元`
  }
}

function onCompanyAChange(event) {
  compareStore.setCompanyA(compareStore.findStockOptionByCode(event.target.value))
  compareStore.fetchCompareData()
}

function onCompanyBChange(event) {
  compareStore.setCompanyB(compareStore.findStockOptionByCode(event.target.value))
  compareStore.fetchCompareData()
}

function onYearChange(event) {
  compareStore.setSelectedYear(event.target.value)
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
      indicator: data.dimensions.map((dimension) => ({ name: dimension, max: 100 })),
      splitArea: {
        areaStyle: {
          color: ['rgba(36, 87, 245, 0.02)', 'rgba(36, 87, 245, 0.04)']
        }
      }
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
  gap: 24px;
}

.compare-selector {
  display: grid;
  gap: 18px;
}

.selector-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr);
  gap: 12px;
  align-items: end;
}

.selector-grid--secondary {
  grid-template-columns: minmax(0, 1fr);
}

.selector-field {
  display: grid;
  gap: 8px;
}

.selector-field span {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
  font-weight: 700;
}

.swap-btn {
  min-width: 92px;
  white-space: nowrap;
}

.selector-actions,
.ai-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.selector-actions .primary-btn {
  min-width: 148px;
  white-space: nowrap;
}

.selector-tip {
  color: var(--color-text-secondary);
  font-size: 0.9rem;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
}

.company-overview {
  display: grid;
  gap: 16px;
}

.company-overview h2 {
  font-size: 1.8rem;
}

.company-overview p {
  color: var(--color-text-secondary);
}

.company-overview--accent {
  background: linear-gradient(180deg, rgba(255, 140, 66, 0.08), rgba(255, 255, 255, 0.88));
}

.overview-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.overview-metrics div {
  padding: 14px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
}

.overview-metrics span {
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-secondary);
  font-size: 0.84rem;
}

.overview-metrics strong {
  font-size: 1.08rem;
  font-variant-numeric: tabular-nums;
}

.metric-board,
.radar-section,
.ai-section {
  display: grid;
  gap: 18px;
}

.metric-table {
  display: grid;
  grid-template-columns: minmax(140px, 0.9fr) repeat(3, minmax(0, 1fr));
  border: 1px solid var(--color-border-light);
  border-radius: 20px;
  overflow: hidden;
}

.metric-table__head,
.metric-table__cell {
  padding: 15px 18px;
  border-bottom: 1px solid var(--color-border-light);
  background: rgba(255, 255, 255, 0.76);
}

.metric-table__head {
  font-weight: 700;
  color: var(--color-text-secondary);
  background: rgba(248, 250, 252, 0.92);
}

.metric-table__label {
  font-weight: 700;
  color: var(--color-text-primary);
}

.metric-advantage {
  display: grid;
  gap: 4px;
}

.metric-advantage span {
  color: var(--color-text-secondary);
  font-size: 0.84rem;
}

.compare-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.1fr) minmax(360px, 0.9fr);
  gap: 20px;
}

.ai-grid {
  display: grid;
  gap: 14px;
}

.ai-card {
  padding: 16px;
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.74);
  border: 1px solid var(--color-border-light);
}

.ai-card h3 {
  margin-bottom: 8px;
}

.ai-card p {
  line-height: 1.8;
}

.compare-view > .empty-state-card {
  display: grid;
  place-items: center;
  gap: 12px;
  min-height: clamp(180px, 24vh, 240px);
  padding: 36px 28px;
  text-align: center;
  border: 1px dashed rgba(36, 87, 245, 0.16);
  background:
    radial-gradient(circle at top right, rgba(36, 87, 245, 0.06), transparent 28%),
    linear-gradient(180deg, rgba(255, 255, 255, 0.9), rgba(247, 250, 255, 0.94));
}

@media (max-width: 1100px) {
  .compare-grid,
  .overview-grid {
    grid-template-columns: 1fr;
  }

  .selector-grid {
    grid-template-columns: 1fr;
  }

  .selector-actions,
  .ai-header {
    flex-direction: column;
    align-items: flex-start;
  }
}

@media (max-width: 768px) {
  .metric-table,
  .overview-metrics {
    grid-template-columns: 1fr;
  }
}
</style>
