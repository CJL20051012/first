<template>
  <main class="page page--wide detail-view">
    <div class="detail-layout">
      <section class="detail-main">
        <header class="stock-header card">
          <div>
            <div class="stock-title">
              <h1>{{ stock.name }}</h1>
              <strong>{{ stock.code }}</strong>
              <span class="tag tag-success">{{ marketLabel }}</span>
              <button
                class="star"
                :class="{ 'is-favorite': isFavorite }"
                type="button"
                :aria-pressed="String(isFavorite)"
                @click="toggleFavorite"
              >
                {{ isFavorite ? '★' : '☆' }}
              </button>
            </div>
            <div class="quote-row">
              <strong class="quote-price mono">{{ displayPrice }}</strong>
              <span :class="changeClass">{{ displayChange }}</span>
              <small>{{ stockMetaText }}</small>
            </div>
          </div>

          <div class="stock-actions">
            <button class="btn btn-primary" type="button" :disabled="favoriteBusy" @click="toggleFavorite">
              {{ favoriteButtonText }}
            </button>
            <button class="btn btn-muted" type="button" @click="shareStock">分享</button>
          </div>

          <div class="quote-metrics">
            <div v-for="metric in headerMetrics" :key="metric.label">
              <span>{{ metric.label }}</span>
              <strong>{{ metric.value }}</strong>
            </div>
          </div>
        </header>

        <section class="card card-pad year-card">
          <div class="panel-title">
            <div>
              <h2 class="section-title">年度财务摘要</h2>
              <p class="section-hint">切换年份后会同步调用单年财务接口并更新摘要、图表和研报列表。</p>
            </div>
            <select v-model="selectedYearModel" class="select year-select">
              <option v-for="year in yearOptions" :key="year" :value="year">{{ year }} FY</option>
            </select>
          </div>

          <div v-if="!currentFinancial" class="state-card">
            <strong>暂无财务数据</strong>
            <p>财务趋势和单年摘要返回后，这里会展示所选年份的关键指标。</p>
          </div>
          <div v-else class="metric-summary-grid">
            <div>
              <span>营业收入</span>
              <strong>{{ formatMoney(currentFinancial.revenue) }}</strong>
              <small>营收同比 {{ formatSignedPercent(currentFinancial.yoyRevenue) }}</small>
            </div>
            <div>
              <span>净利润</span>
              <strong>{{ formatMoney(currentFinancial.netProfit) }}</strong>
              <small>净利同比 {{ formatSignedPercent(currentFinancial.yoyNetProfit) }}</small>
            </div>
            <div>
              <span>ROE</span>
              <strong>{{ formatRatio(currentFinancial.roe) }}</strong>
              <small>资产负债率 {{ formatRatio(currentFinancial.debtRatio) }}</small>
            </div>
            <div>
              <span>经营现金流</span>
              <strong>{{ formatMoney(currentFinancial.operatingCashFlow) }}</strong>
              <small>毛利率 {{ formatRatio(currentFinancial.grossMargin) }}</small>
            </div>
          </div>
        </section>

        <section class="chart-card card card-pad">
          <div class="chart-tabs">
            <button
              v-for="tab in chartTabs"
              :key="tab.key"
              :class="{ active: activeChartTab === tab.key }"
              type="button"
              @click="activeChartTab = tab.key"
            >
              {{ tab.label }}
            </button>
          </div>
          <ChartWrapper :option="chartOption" height="360px" />
        </section>

        <section class="financial-card card card-pad">
          <div class="panel-title">
            <h2 class="section-title">保存的研报快照</h2>
            <RouterLink to="/reports">查看全部</RouterLink>
          </div>
          <div v-if="reports.length" class="report-list">
            <button
              v-for="report in reports"
              :key="report.id || report.title"
              type="button"
              class="report-snippet"
              @click="viewReports"
            >
              <p>{{ report.title }}</p>
              <time>{{ report.date || '--' }}</time>
            </button>
          </div>
          <div v-else class="state-card">
            <strong>暂无已保存快照</strong>
            <p>生成并保存当前年份研报后，这里会展示可复查的历史记录。</p>
          </div>
        </section>
      </section>

      <aside class="detail-aside">
        <section v-if="aiContent || aiLoading || aiError" class="card card-pad">
          <div class="panel-title">
            <h2 class="section-title">AI 快速解读</h2>
            <span v-if="aiProvider" class="text-xs text-secondary">{{ aiProvider }}</span>
          </div>
          <div v-if="aiLoading" class="loading-state">AI 分析中...</div>
          <div v-else-if="aiError" class="state-card state-card--error">
            <strong>解读失败</strong>
            <p>{{ aiError }}</p>
          </div>
          <pre v-else class="ai-content">{{ aiContent }}</pre>
          <p v-if="aiFallback" class="section-hint">当前为降级内容，后端 AI 不可用时会自动切换。</p>
        </section>

        <section class="card card-pad">
          <div class="panel-title">
            <h2 class="section-title">研报动作</h2>
            <span>{{ selectedYearModel }} FY</span>
          </div>
          <div class="action-list">
            <button class="btn btn-primary" type="button" @click="askAi">
              {{ reportStore.reportLoading ? '生成中...' : '生成结构化研报' }}
            </button>
            <button class="btn btn-muted" type="button" :disabled="reportStore.saveLoading || !currentReport" @click="saveGeneratedReport">
              {{ reportStore.saveLoading ? '保存中...' : '保存当前研报' }}
            </button>
            <button class="btn btn-muted" type="button" :disabled="reportStore.reportLoading" @click="updateSavedReport">
              更新当前年份快照
            </button>
            <button class="btn btn-ghost" type="button" @click="exportSavedSnapshot">导出已保存快照</button>
            <button class="btn btn-ghost" type="button" @click="viewReports">查看研报中心</button>
          </div>
        </section>

        <section v-if="userStore.isLoggedIn" class="card card-pad note-editor">
          <div class="panel-title">
            <h2 class="section-title">我的研究笔记</h2>
            <span>{{ selectedYearModel }} FY</span>
          </div>
          <div v-if="noteLoading" class="loading-state">笔记同步中...</div>
          <template v-else>
            <label>
              <span>研究状态</span>
              <select v-model="researchNote.researchStatus" class="select">
                <option value="watching">观察中</option>
                <option value="researching">研究中</option>
                <option value="holding">持有</option>
                <option value="archived">已归档</option>
              </select>
            </label>
            <label>
              <span>标签</span>
              <input v-model.trim="researchNote.tags" class="field" type="text" placeholder="如：价值投资、长期跟踪" />
            </label>
            <label>
              <span>笔记</span>
              <textarea v-model.trim="researchNote.note" class="field" rows="6" placeholder="记录你的研究结论、验证问题和风险跟踪"></textarea>
            </label>
            <button class="btn btn-primary" type="button" :disabled="noteSaving" @click="handleSaveNote">
              {{ noteSaving ? '保存中...' : '保存笔记' }}
            </button>
          </template>
        </section>
      </aside>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ChartWrapper from '@/components/ChartWrapper.vue'
import { useAI } from '@/composables/useAI.js'
import { getResearchNote, saveResearchNote } from '@/api/user.js'
import { useResearchReportStore } from '@/stores/research-report.js'
import { useStockStore } from '@/stores/stock.js'
import { useUserStore } from '@/stores/user.js'
import { copyText } from '@/utils/download.js'
import { formatCompactNumber, formatDate, formatPercent, formatStockSymbol } from '@/utils/format.js'
import { notifyError, notifyInfo, notifySuccess } from '@/utils/notify.js'

const chartTabs = [
  { key: 'revenue', label: '营收' },
  { key: 'netProfit', label: '净利润' },
  { key: 'roe', label: 'ROE' },
  { key: 'debtRatio', label: '负债率' }
]

const route = useRoute()
const router = useRouter()
const stockStore = useStockStore()
const userStore = useUserStore()
const reportStore = useResearchReportStore()
const {
  content: aiContent,
  loading: aiLoading,
  error: aiError,
  provider: aiProvider,
  fallback: aiFallback,
  fetchAI
} = useAI()

const activeChartTab = ref('revenue')
const favoriteBusy = ref(false)
const researchNote = ref(createEmptyResearchNote())
const noteLoading = ref(false)
const noteSaving = ref(false)

const code = computed(() => String(route.params.code || '600519'))
const selectedYearModel = computed({
  get: () => Number(stockStore.selectedYear || 2024),
  set: (value) => {
    stockStore.setYear(Number(value))
  }
})
const yearOptions = computed(() => {
  const trendYears = stockStore.financialTrend
    .map((item) => Number(item?.year || 0))
    .filter((value) => value > 0)
  const uniqueYears = [...new Set([...trendYears, selectedYearModel.value])].sort((a, b) => b - a)
  return uniqueYears.length ? uniqueYears : [2024, 2023, 2022, 2021]
})
const emptyStock = computed(() => ({
  code: code.value,
  name: `股票 ${formatStockSymbol(code.value)}`
}))
const stock = computed(() => {
  return stockStore.currentStock?.code === code.value ? stockStore.currentStock : emptyStock.value
})
const currentFinancial = computed(() => {
  const byYear = stockStore.financialDataByYear[selectedYearModel.value]
  if (byYear) {
    return byYear
  }

  const trend = stockStore.financialTrend
  return trend.length ? trend[trend.length - 1] : null
})
const currentReport = computed(() => {
  return reportStore.currentReport && reportStore.currentCode === code.value
    ? reportStore.currentReport
    : null
})
const savedCurrentYearSnapshot = computed(() => {
  return reportStore.reports.find(
    (report) => report.stockCode === code.value && Number(report.year) === Number(selectedYearModel.value)
  )
})
const reports = computed(() => {
  return reportStore.reports.slice(0, 3).map((report) => ({
    id: report.id,
    title: report.title || `${report.stockName || report.stockCode} ${report.year || selectedYearModel.value} 年研究报告`,
    date: formatDate(report.createTime) || String(report.year || '')
  }))
})
const marketLabel = computed(() => stock.value.market || stock.value.exchange || stock.value.industry || 'A 股')
const displayPrice = computed(() => {
  return hasNumber(stock.value.price)
    ? Number(stock.value.price).toLocaleString('zh-CN', { minimumFractionDigits: 2 })
    : '--'
})
const displayChange = computed(() => {
  if (!hasNumber(stock.value.change)) {
    return '涨跌幅 --'
  }

  const value = Number(stock.value.change)
  return `${value >= 0 ? '+' : ''}${value.toFixed(2)}%`
})
const changeClass = computed(() => (Number(stock.value.change || 0) >= 0 ? 'text-success' : 'text-danger'))
const stockMetaText = computed(() => {
  return stock.value.listingDate
    ? `上市日期：${stock.value.listingDate}`
    : `代码：${formatStockSymbol(stock.value.code || code.value)}`
})
const isFavorite = computed(() => userStore.favorites.some((item) => item.code === stock.value.code))
const favoriteButtonText = computed(() => {
  if (favoriteBusy.value) {
    return '处理中...'
  }

  return isFavorite.value ? '已加入自选' : '加入自选'
})
const headerMetrics = computed(() => [
  { label: '行业', value: stock.value.industry || '--' },
  { label: '交易所', value: stock.value.exchange || stock.value.market || '--' },
  { label: '总市值', value: stock.value.marketCap || '--' },
  { label: 'PE', value: formatRawNumber(stock.value.pe) },
  { label: 'PB', value: formatRawNumber(stock.value.pb) },
  { label: 'ROE', value: formatRatio(stock.value.roe ?? currentFinancial.value?.roe) }
])

const chartOption = computed(() => {
  const activeKey = activeChartTab.value
  const chartData = stockStore.financialTrend.length
    ? stockStore.financialTrend.map((item) => [String(item.year), Number(item[activeKey] || 0)])
    : []

  return {
    tooltip: { trigger: 'axis' },
    grid: { left: 24, right: 24, top: 24, bottom: 24 },
    xAxis: {
      type: 'category',
      data: chartData.map((item) => item[0]),
      axisLine: { show: false },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      position: 'right',
      axisLine: { show: false },
      axisTick: { show: false },
      splitLine: { lineStyle: { color: '#eef2f7' } }
    },
    series: [
      {
        name: activeChartTab.value,
        type: 'line',
        data: chartData.map((item) => item[1]),
        smooth: true,
        showSymbol: false,
        lineStyle: { color: '#2f9d62', width: 3 },
        areaStyle: { color: 'rgba(47,157,98,.16)' }
      }
    ]
  }
})

function createEmptyResearchNote() {
  return {
    tags: '',
    note: '',
    researchStatus: 'watching'
  }
}

function normalizeResearchNote(note = {}) {
  return {
    tags: note.tags || '',
    note: note.note || '',
    researchStatus: note.researchStatus || 'watching'
  }
}

async function loadResearchNote() {
  researchNote.value = createEmptyResearchNote()
  if (!userStore.isLoggedIn) {
    noteLoading.value = false
    return
  }

  noteLoading.value = true
  try {
    researchNote.value = normalizeResearchNote(await getResearchNote(code.value))
  } catch {
    researchNote.value = createEmptyResearchNote()
  } finally {
    noteLoading.value = false
  }
}

function hasNumber(value) {
  return value !== null && value !== undefined && value !== '' && !Number.isNaN(Number(value))
}

function normalizedPercent(value) {
  if (!hasNumber(value)) {
    return null
  }

  const numeric = Number(value)
  return Math.abs(numeric) > 1 ? numeric / 100 : numeric
}

function formatMoney(value) {
  return hasNumber(value) ? `${formatCompactNumber(Number(value))} 亿` : '--'
}

function formatRatio(value) {
  const normalized = normalizedPercent(value)
  return normalized === null ? '--' : formatPercent(normalized)
}

function formatSignedPercent(value) {
  const normalized = normalizedPercent(value)
  if (normalized === null) {
    return '--'
  }

  const percent = normalized * 100
  return `${percent >= 0 ? '+' : ''}${percent.toFixed(1)}%`
}

function formatRawNumber(value) {
  return hasNumber(value) ? Number(value).toFixed(2) : '--'
}

function ensureLogin() {
  if (userStore.isLoggedIn) {
    return true
  }

  notifyInfo('登录后即可同步自选股、研究笔记和已保存研报')
  router.push('/login')
  return false
}

async function toggleFavorite() {
  if (!ensureLogin() || favoriteBusy.value) {
    return
  }

  favoriteBusy.value = true
  try {
    if (isFavorite.value) {
      await userStore.removeFavorite(stock.value.code)
      notifySuccess('已从自选中移除')
    } else {
      await userStore.addFavorite({ code: stock.value.code, name: stock.value.name })
      notifySuccess('已加入自选')
    }
  } catch (error) {
    notifyError(error?.message || '自选操作失败')
  } finally {
    favoriteBusy.value = false
  }
}

async function handleSaveNote() {
  if (!ensureLogin() || noteSaving.value) {
    return
  }

  noteSaving.value = true
  try {
    await saveResearchNote({
      stockCode: code.value,
      tags: researchNote.value.tags,
      note: researchNote.value.note,
      researchStatus: researchNote.value.researchStatus
    })
    notifySuccess('研究笔记已保存')
  } catch (error) {
    notifyError(error?.message || '研究笔记保存失败')
  } finally {
    noteSaving.value = false
  }
}

async function shareStock() {
  const url = typeof window === 'undefined' ? `/stock/${stock.value.code}` : window.location.href
  const ok = await copyText(`${stock.value.name} ${stock.value.code} ${url}`)
  notifyInfo(ok ? '股票链接已复制' : '复制失败，请手动复制地址栏链接')
}

async function askAi() {
  try {
    await reportStore.generateReport(code.value, selectedYearModel.value, stock.value.name)
    notifySuccess('结构化研报已生成')
  } catch (error) {
    notifyError(error?.message || '结构化研报生成失败')
  }
}

async function saveGeneratedReport() {
  if (!ensureLogin()) {
    return
  }

  if (!currentReport.value) {
    await askAi()
  }
  if (!reportStore.currentReport) {
    return
  }

  try {
    await reportStore.saveCurrentReport()
    await loadSavedReports()
    notifySuccess('研究报告已保存')
  } catch (error) {
    notifyError(error?.message || '研究报告保存失败')
  }
}

async function updateSavedReport() {
  if (!ensureLogin()) {
    return
  }

  try {
    await reportStore.generateReport(code.value, selectedYearModel.value, stock.value.name)
    await reportStore.saveCurrentReport()
    await loadSavedReports()
    notifySuccess('当前年份快照已更新')
  } catch (error) {
    notifyError(error?.message || '快照更新失败')
  }
}

function exportSavedSnapshot() {
  if (!savedCurrentYearSnapshot.value) {
    notifyInfo('当前年份暂无已保存快照')
    return
  }

  reportStore.exportSnapshotMarkdown(savedCurrentYearSnapshot.value)
  notifySuccess('已开始导出快照')
}

function viewReports() {
  router.push('/reports')
}

function loadSavedReports() {
  return reportStore.fetchReports({
    page: 1,
    size: 3,
    keyword: code.value,
    year: selectedYearModel.value,
    sort: 'created_desc'
  })
}

function loadQuickAI() {
  return fetchAI(code.value, selectedYearModel.value)
}

async function loadDetailData() {
  await stockStore.fetchStockData(code.value).catch(() => {})
  await stockStore.fetchFinancialYear(code.value, selectedYearModel.value).catch(() => {})
  loadQuickAI()
  loadResearchNote()
  loadSavedReports().catch(() => {})
  if (userStore.isLoggedIn) {
    userStore.fetchFavorites({ force: true }).catch(() => {})
  }
}

onMounted(loadDetailData)

watch(code, () => {
  loadDetailData()
})

watch(selectedYearModel, () => {
  stockStore.fetchFinancialYear(code.value, selectedYearModel.value).catch(() => {})
  loadQuickAI()
  loadSavedReports().catch(() => {})
})
</script>

<style scoped>
.detail-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 380px;
  gap: 28px;
}

.detail-main,
.detail-aside {
  display: grid;
  gap: 24px;
}

.stock-header {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 24px;
  padding: 28px;
}

.stock-title {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  align-items: center;
}

.stock-title h1 {
  margin: 0;
  font-size: 32px;
}

.stock-title > strong {
  color: var(--color-text-secondary);
  font-size: 26px;
}

.star {
  border: 0;
  background: transparent;
  color: var(--color-primary);
  font-size: 20px;
}

.star.is-favorite {
  color: var(--color-warning);
}

.quote-row {
  display: flex;
  gap: 18px;
  align-items: end;
  margin-top: 22px;
}

.quote-price {
  color: var(--color-success);
  font-size: 56px;
  line-height: 0.9;
}

.quote-row small {
  color: var(--color-text-secondary);
}

.stock-actions {
  display: flex;
  gap: 12px;
}

.quote-metrics {
  grid-column: 1 / -1;
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px 28px;
}

.quote-metrics span {
  display: block;
  margin-bottom: 6px;
  color: var(--color-text-secondary);
  font-size: 12px;
}

.year-card .panel-title,
.financial-card .panel-title {
  margin-bottom: 18px;
}

.section-title {
  margin: 0 0 8px;
}

.section-hint {
  margin: 0;
  color: var(--color-text-secondary);
}

.year-select {
  min-width: 140px;
}

.metric-summary-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.metric-summary-grid > div {
  display: grid;
  gap: 8px;
  padding: 18px;
  border-radius: 16px;
  background: #f5f7fa;
}

.metric-summary-grid span,
.metric-summary-grid small {
  color: var(--color-text-secondary);
}

.chart-tabs {
  display: flex;
  gap: 10px;
  margin-bottom: 20px;
}

.chart-tabs button {
  border: 0;
  border-radius: 10px;
  padding: 10px 16px;
  background: #f0f3f7;
  color: var(--color-text-secondary);
}

.chart-tabs .active {
  background: var(--color-primary);
  color: #fff;
}

.report-list {
  display: grid;
  gap: 12px;
}

.report-snippet {
  width: 100%;
  display: grid;
  grid-template-columns: 1fr 80px;
  gap: 12px;
  border: 0;
  border-radius: 12px;
  padding: 14px 16px;
  background: #f3f5f8;
  color: var(--color-text-primary);
  text-align: left;
}

.report-snippet p {
  margin: 0;
  line-height: 1.55;
}

.report-snippet time {
  color: var(--color-text-secondary);
}

.action-list {
  display: grid;
  gap: 10px;
}

.state-card {
  display: grid;
  gap: 10px;
  padding: 22px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
}

.state-card--error {
  border-color: rgba(181, 24, 34, 0.28);
  background: #fff8f8;
}

.loading-state {
  color: var(--color-text-secondary);
}

.ai-content {
  margin: 0;
  white-space: pre-wrap;
  line-height: 1.8;
  color: var(--color-text-secondary);
}

.note-editor {
  display: grid;
  gap: 14px;
}

.note-editor label {
  display: grid;
  gap: 8px;
}

.field,
.select {
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: 10px;
  padding: 10px 12px;
  background: #fff;
  color: var(--color-text-primary);
}

.note-editor textarea.field {
  min-height: 120px;
  resize: vertical;
}

@media (max-width: 1120px) {
  .detail-layout,
  .metric-summary-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 720px) {
  .stock-header,
  .quote-metrics,
  .quote-row,
  .stock-actions {
    grid-template-columns: 1fr;
    flex-direction: column;
    align-items: flex-start;
  }

  .quote-price {
    font-size: 44px;
  }
}
</style>
