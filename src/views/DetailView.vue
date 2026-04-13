<template>
  <div class="page-container page-shell detail-view">
    <div v-if="stockStore.detailLoading && !stockStore.currentStock" class="status-block">正在加载股票详情...</div>
    <div v-else-if="stockStore.detailError && !stockStore.currentStock" class="status-block error">
      {{ stockStore.detailError }}
    </div>
    <div v-else class="detail-grid">
      <section class="hero-card card">
        <div class="hero-card__left">
          <span class="pill-badge">单股研究工作台</span>
          <h1>{{ stockStore.currentStock?.name || '加载中' }}</h1>
          <p>{{ stockSymbol }}</p>
          <div class="hero-tags">
            <span class="pill-badge">{{ stockStore.currentStock?.industry || '行业待补充' }}</span>
            <span class="pill-badge">上市日期：{{ stockStore.currentStock?.listingDate || '--' }}</span>
            <span class="pill-badge">总市值：{{ stockStore.currentStock?.marketCap || '--' }}</span>
          </div>
          <div class="info-strip">
            <span class="info-chip"><strong>{{ stockStore.selectedYear }}</strong> 年度视图</span>
            <span class="info-chip"><strong>{{ selectedTabLabel }}</strong> 当前观察维度</span>
            <span class="info-chip"><strong>真实数据</strong> 优先来自本地落库快照</span>
          </div>
        </div>
        <div class="hero-card__actions">
          <button class="primary-btn" type="button" @click="handleAddToCompare">加入对比</button>
          <button class="ghost-btn" type="button" @click="toggleFavorite">
            {{ isFavorited ? '已在观察池' : '加入观察池' }}
          </button>
          <button class="soft-btn" type="button" @click="handleGenerateReport">生成报告</button>
        </div>
      </section>

      <section class="metric-card-grid">
        <article v-for="card in metricCards" :key="card.label" class="metric-card card">
          <span>{{ card.label }}</span>
          <strong>{{ card.value }}</strong>
          <p>{{ card.tip }}</p>
        </article>
      </section>

      <div class="multi-column">
        <StockSummaryPanel
          :stock="stockStore.currentStock"
          :stock-code="stockSymbol"
          :years="years"
          :selected-year="stockStore.selectedYear"
          :gross-margin="currentFinancial ? formatPercent(currentFinancial.grossMargin) : '--'"
          :net-profit="currentFinancial ? `${formatCompactNumber(currentFinancial.netProfit)} 亿元` : '--'"
          :roe="currentFinancial ? formatPercent(currentFinancial.roe) : '--'"
          @select-year="handleYearClick"
        />

        <div class="content-column">
          <p v-if="favoriteFeedback" class="feedback-banner success favorite-feedback">{{ favoriteFeedback }}</p>
          <p class="feedback-banner" :class="hasFinancialData ? '' : 'warning'">
            {{
              hasFinancialData
                ? `当前已切换到 ${stockStore.selectedYear} 年，可继续查看趋势图、表格、AI 解读与结构化报告。`
                : '当前股票尚未补齐完整财务数据，页面会优先展示已同步到的基础信息。'
            }}
          </p>

          <section class="card trend-switcher">
            <div class="section-header">
              <div>
                <h2 class="section-title">指标趋势图</h2>
                <p class="section-subtitle">支持切换不同指标组，而不是固定只看营收与净利润。</p>
              </div>
            </div>
            <div class="tab-row">
              <button
                v-for="tab in tabs"
                :key="tab.key"
                type="button"
                class="ghost-btn tab-btn"
                :class="{ active: stockStore.selectedTab === tab.key }"
                @click="handleTabClick(tab.key)"
              >
                {{ tab.label }}
              </button>
            </div>
            <FinancialTrendPanel
              :tabs="tabs"
              :selected-tab="stockStore.selectedTab"
              :loading="stockStore.trendLoading"
              :error="stockStore.trendError"
              :has-data="hasFinancialData"
              :option="chartOption"
              @select-tab="handleTabClick"
            />
          </section>

          <AIPanel
            :content="aiContent"
            :loading="aiLoading"
            :error="aiError"
            @regenerate="handleRegenerate"
          />

          <FinancialTablePanel
            :financial="currentFinancial"
            :rows="tableRows"
            :loading="stockStore.trendLoading"
            :error="stockStore.trendError"
          />

          <section class="card report-workflow">
            <div class="ai-header">
              <div>
                <h2 class="section-title">研究报告中心</h2>
                <p class="section-subtitle">从生成报告、保存快照到导出文件，形成完整的研究沉淀流程。</p>
              </div>
              <div class="report-actions">
                <button class="primary-btn" type="button" @click="handleGenerateReport">生成报告</button>
                <button class="ghost-btn" type="button" @click="handleSaveReport">保存快照</button>
                <button class="ghost-btn" type="button" @click="handleExportMarkdown">导出 Markdown</button>
                <button class="soft-btn" type="button" @click="handleExportHtml">导出 HTML</button>
                <button class="soft-btn" type="button" @click="handlePrintReport">打印友好预览</button>
              </div>
            </div>

            <div v-if="reportStore.reportLoading" class="status-block">正在生成结构化报告...</div>
            <div v-else-if="reportStore.reportError" class="status-block error">{{ reportStore.reportError }}</div>
            <div v-else-if="activeReport" class="report-grid">
              <article v-for="section in reportSections" :key="section.title" class="report-section">
                <h3>{{ section.title }}</h3>
                <p>{{ section.content }}</p>
              </article>
            </div>
            <div v-else class="empty-state-card">
              <strong>研究报告还没生成</strong>
              <p>点击“生成报告”后，这里会输出公司概况、财务质量、成长性、现金流、风险与 AI 结论。</p>
            </div>
          </section>
        </div>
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
import { formatCompactNumber, formatPercent, formatStockSymbol } from '@/utils/format.js'
import { notifyError } from '@/utils/notify.js'

const route = useRoute()
const router = useRouter()
const stockStore = useStockStore()
const stockCode = computed(() => String(route.params.code || ''))
const stockSymbol = computed(() => formatStockSymbol(stockCode.value))
const stockDetailApi = useStockDetail(stockCode)
const {
  aiContent,
  aiLoading,
  aiError,
  currentFinancial,
  favoriteFeedback,
  isFavorited,
  loadDetail,
  toggleFavorite,
  fetchAI,
  generateResearchReport,
  saveResearchReport,
  exportMarkdownReport,
  exportPrintHtml,
  printResearchReport
} = stockDetailApi

const reportStore = computed(
  () =>
    stockDetailApi.reportStore || {
      currentReport: null,
      currentCode: '',
      currentYear: null,
      reportLoading: false,
      reportError: ''
    }
)

const fallbackYears = [2019, 2020, 2021, 2022, 2023, 2024]
const tabs = [
  { key: 'profitability', label: '盈利能力' },
  { key: 'growth', label: '成长能力' },
  { key: 'solvency', label: '偿债能力' },
  { key: 'cashflow', label: '现金流' }
]
const selectedTabLabel = computed(
  () => tabs.find((item) => item.key === stockStore.selectedTab)?.label || '盈利能力'
)

const years = computed(() =>
  stockStore.financialTrend.length > 0
    ? stockStore.financialTrend.map((item) => item.year)
    : fallbackYears
)
const hasFinancialData = computed(() => stockStore.financialTrend.length > 0)

const chartSeriesMap = computed(() => ({
  profitability: [
    { name: 'ROE', valueKey: 'roe', formatter: (value) => Number((value || 0) * 100).toFixed(1) },
    {
      name: '毛利率',
      valueKey: 'grossMargin',
      formatter: (value) => Number((value || 0) * 100).toFixed(1)
    }
  ],
  growth: [
    { name: '营收同比', valueKey: 'yoyRevenue', formatter: (value) => Number((value || 0) * 100).toFixed(1) },
    {
      name: '净利同比',
      valueKey: 'yoyNetProfit',
      formatter: (value) => Number((value || 0) * 100).toFixed(1)
    }
  ],
  solvency: [
    {
      name: '资产负债率',
      valueKey: 'debtRatio',
      formatter: (value) => Number((value || 0) * 100).toFixed(1)
    }
  ],
  cashflow: [
    { name: '经营现金流', valueKey: 'operatingCashFlow' },
    { name: '净利润', valueKey: 'netProfit' }
  ]
}))

const chartOption = computed(() => {
  if (!hasFinancialData.value) {
    return {}
  }

  const seriesGroup =
    chartSeriesMap.value[stockStore.selectedTab] || chartSeriesMap.value.profitability
  const palette = ['#2457f5', '#0f9f6e', '#ff8c42']

  return {
    tooltip: { trigger: 'axis' },
    legend: {
      data: seriesGroup.map((item) => item.name),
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
    series: seriesGroup.map((item, index) => ({
      name: item.name,
      type: 'line',
      smooth: true,
      data: stockStore.financialTrend.map((entry) =>
        item.formatter ? item.formatter(entry[item.valueKey]) : entry[item.valueKey]
      ),
      itemStyle: { color: palette[index] || '#2457f5' },
      lineStyle: { color: palette[index] || '#2457f5', width: 3 },
      areaStyle: index === 0 ? { color: 'rgba(36, 87, 245, 0.08)' } : undefined
    }))
  }
})

const tableRows = computed(() => {
  if (!currentFinancial.value) {
    return []
  }

  return [
    { label: '营业收入', value: `${formatCompactNumber(currentFinancial.value.revenue)} 亿元` },
    { label: '净利润', value: `${formatCompactNumber(currentFinancial.value.netProfit)} 亿元` },
    { label: '毛利率', value: formatPercent(currentFinancial.value.grossMargin) },
    { label: 'ROE', value: formatPercent(currentFinancial.value.roe) },
    { label: '资产负债率', value: formatPercent(currentFinancial.value.debtRatio) },
    {
      label: '经营性现金流',
      value: `${formatCompactNumber(currentFinancial.value.operatingCashFlow)} 亿元`
    },
    { label: '营收同比增长', value: formatPercent(currentFinancial.value.yoyRevenue) },
    { label: '净利润同比增长', value: formatPercent(currentFinancial.value.yoyNetProfit) }
  ]
})

const metricCards = computed(() => {
  if (!currentFinancial.value) {
    return []
  }

  return [
    {
      label: '盈利质量',
      value: formatPercent(currentFinancial.value.roe) || '--',
      tip:
        currentFinancial.value.roe >= 0.2
          ? 'ROE 处于较强区间，盈利质量偏优。'
          : 'ROE 仍可继续跟踪，观察利润兑现能力。'
    },
    {
      label: '杠杆结构',
      value: formatPercent(currentFinancial.value.debtRatio) || '--',
      tip:
        currentFinancial.value.debtRatio <= 0.5
          ? '资产负债率相对稳健，偿债压力可控。'
          : '杠杆偏高，建议结合行业属性继续观察。'
    },
    {
      label: '成长性',
      value: formatPercent(currentFinancial.value.yoyRevenue) || '--',
      tip:
        currentFinancial.value.yoyRevenue >= 0.1
          ? '营收保持较快增长，成长弹性较好。'
          : '营收增速趋缓，需要结合净利增速一起判断。'
    },
    {
      label: '现金流',
      value: `${formatCompactNumber(currentFinancial.value.operatingCashFlow)} 亿元`,
      tip:
        currentFinancial.value.operatingCashFlow >= currentFinancial.value.netProfit
          ? '经营现金流覆盖利润，含金量较高。'
          : '现金流覆盖能力一般，需继续跟踪。'
    }
  ]
})

const activeReport = computed(() => {
  if (
    reportStore.value.currentCode === stockCode.value &&
    reportStore.value.currentYear === stockStore.selectedYear
  ) {
    return reportStore.value.currentReport
  }

  return null
})

const reportSections = computed(() =>
  activeReport.value
    ? buildReportSections(activeReport.value)
    : []
)

function buildReportSections(report) {
  const structuredBlocks = Array.isArray(report.aiAnalysisBlocks)
    ? report.aiAnalysisBlocks.map((block) => ({
        title: block.title,
        content: block.content
      }))
    : []

  const baseSections = structuredBlocks.length
    ? structuredBlocks
    : [
        { title: '摘要', content: report.summary },
        { title: '公司概况', content: report.companyProfile },
        { title: '财务亮点', content: report.financialHighlights },
        { title: '成长性分析', content: report.growthAnalysis },
        { title: '现金流分析', content: report.cashflowAnalysis },
        { title: '风险提示', content: report.riskSignals },
        { title: 'AI 总结', content: report.aiConclusion }
      ]

  const factorScore = report.factorScorecard?.factorScore
  const warnings = Array.isArray(report.dataQualityWarnings) ? report.dataQualityWarnings : []

  return [
    ...baseSections,
    {
      title: '因子评分',
      content:
        factorScore == null
          ? '暂无因子评分'
          : `综合因子 ${Number(factorScore).toFixed(1)}，用于辅助比较盈利、成长、偿债、估值和现金流质量。`
    },
    {
      title: '数据质量',
      content: warnings.length ? warnings.join('；') : '暂无数据质量提示'
    }
  ]
}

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
  compareStore.setSelectedYear(stockStore.selectedYear)
  router.push('/compare')
}

function handleRegenerate() {
  if (stockStore.currentStock) {
    fetchAI(stockCode.value, stockStore.selectedYear)
  }
}

async function handleGenerateReport() {
  try {
    await generateResearchReport()
  } catch (error) {
    notifyError(error?.message || '研究报告生成失败')
  }
}

async function handleSaveReport() {
  try {
    await saveResearchReport()
  } catch (error) {
    notifyError(error?.message || '研究报告保存失败')
  }
}

async function handleExportMarkdown() {
  try {
    await exportMarkdownReport()
  } catch (error) {
    notifyError(error?.message || 'Markdown 导出失败')
  }
}

async function handleExportHtml() {
  try {
    await exportPrintHtml()
  } catch (error) {
    notifyError(error?.message || 'HTML 导出失败')
  }
}

async function handlePrintReport() {
  try {
    await printResearchReport()
  } catch (error) {
    notifyError(error?.message || '打印预览失败')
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
.detail-view {
  gap: 24px;
}

.detail-grid {
  display: grid;
  gap: 24px;
}

.hero-card {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
}

.hero-card__left h1 {
  margin: 16px 0 8px;
  font-size: clamp(2rem, 3vw, 2.8rem);
  letter-spacing: -0.04em;
}

.hero-card__left p {
  color: var(--color-text-secondary);
}

.hero-tags,
.report-actions,
.hero-card__actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.hero-tags {
  margin-top: 18px;
}

.hero-card__actions {
  justify-content: flex-end;
  max-width: 340px;
}

.metric-card-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card {
  display: grid;
  gap: 10px;
}

.metric-card span,
.metric-card p {
  color: var(--color-text-secondary);
}

.metric-card strong {
  font-size: 1.4rem;
}

.content-column {
  display: grid;
  gap: 20px;
}

.trend-switcher,
.report-workflow {
  display: grid;
  gap: 16px;
}

.tab-row {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.tab-btn.active {
  background: rgba(36, 87, 245, 0.12);
  color: var(--color-primary);
}

.favorite-feedback {
  margin-bottom: -4px;
}

.report-grid {
  display: grid;
  gap: 16px;
}

.report-section {
  padding: 18px;
  border-radius: 18px;
  background: rgba(248, 250, 252, 0.74);
  border: 1px solid var(--color-border-light);
}

.report-section h3 {
  margin-bottom: 10px;
}

.report-section p {
  white-space: pre-wrap;
  line-height: 1.8;
  color: var(--color-text-secondary);
}

@media (max-width: 1100px) {
  .metric-card-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 1024px) {
  .hero-card {
    flex-direction: column;
  }

  .hero-card__actions {
    justify-content: flex-start;
  }
}

@media (max-width: 768px) {
  .metric-card-grid {
    grid-template-columns: 1fr;
  }
}
</style>
