<template>
  <main class="page page--wide layout-with-sidebar reports-view">
    <WorkspaceSidebar>
      <div class="workspace-section">
        <div class="workspace-section__head">
          <div>
            <p class="workspace-section__eyebrow">Report Center</p>
            <strong>研报快照概览</strong>
          </div>
          <span class="workspace-section__badge">{{ reportWorkspaceBadge }}</span>
        </div>

        <div class="workspace-metrics">
          <article class="workspace-metric">
            <strong>{{ store.pagination.total }}</strong>
            <span>已保存快照</span>
          </article>
          <article class="workspace-metric">
            <strong>{{ activePage }}</strong>
            <span>当前页码</span>
          </article>
        </div>

        <ul class="workspace-list">
          <li>
            <strong>当前排序</strong>
            <span>{{ activeSortLabel }}</span>
          </li>
          <li>
            <strong>筛选范围</strong>
            <span>{{ activeFilterLabel }}</span>
          </li>
          <li>
            <strong>当前焦点</strong>
            <span>{{ currentReportFocus }}</span>
          </li>
        </ul>
      </div>
    </WorkspaceSidebar>

    <section class="reports-content">
      <div class="reports-head">
        <div>
          <p class="eyebrow">我的研报快照</p>
          <h1>保存、检索和复查已生成的个股研究报告。</h1>
          <p>支持按股票代码、公司名称、摘要关键字和年度快速定位历史快照。</p>
        </div>
        <div class="reports-actions">
          <button class="btn btn-muted" type="button" @click="toggleLayout">
            {{ layoutMode === 'grid' ? '列表视图' : '网格视图' }}
          </button>
          <button class="btn btn-primary" type="button" @click="exportCurrentPage">导出本页</button>
        </div>
      </div>

      <form class="filter-bar" @submit.prevent="applyFilters">
        <label>
          <span>关键字</span>
          <input v-model.trim="keywordInput" type="search" placeholder="股票代码、公司名或摘要" />
        </label>
        <label>
          <span>年份</span>
          <input v-model.trim="yearInput" type="number" inputmode="numeric" min="2000" max="2100" placeholder="全部年份" />
        </label>
        <label>
          <span>排序</span>
          <select v-model="sortInput">
            <option value="created_desc">保存时间从新到旧</option>
            <option value="created_asc">保存时间从旧到新</option>
            <option value="year_desc">报告年份从新到旧</option>
            <option value="year_asc">报告年份从旧到新</option>
          </select>
        </label>
        <div class="filter-actions">
          <label class="quick-filter">
            <input v-model="recentOnlyInput" type="checkbox" />
            最近 30 天
          </label>
          <button class="btn btn-primary" type="submit">查询</button>
          <button class="btn btn-muted" type="button" @click="resetFilters">重置</button>
        </div>
      </form>

      <div class="result-summary">
        <span>共 {{ store.pagination.total }} 份快照</span>
        <span>第 {{ activePage }} / {{ totalPages }} 页</span>
      </div>

      <div v-if="store.reportsLoading" class="loading-state">正在加载研报快照...</div>
      <div v-else-if="store.reportsError" class="state-card state-card--error">
        <strong>研报快照加载失败</strong>
        <p>{{ store.reportsError }}</p>
        <button class="btn btn-primary" type="button" @click="reloadReports">重新加载</button>
      </div>
      <div v-else-if="!visibleReports.length" class="state-card">
        <strong>暂无研报快照</strong>
        <p>当前筛选条件下没有已保存的研报。可先在个股详情页生成并保存研究报告。</p>
      </div>
      <div v-else :class="layoutMode === 'grid' ? 'report-grid' : 'report-list'">
        <article v-for="report in visibleReports" :key="report.id" class="research-card card">
          <div class="research-card__cover">
            <img
              v-if="getReportShowcase(report.stockCode)?.image"
              :src="getReportShowcase(report.stockCode).image"
              :alt="report.stockName || report.stockCode"
              class="research-card__cover-img"
            >
            <div v-else class="research-card__cover-placeholder">
              {{ report.stockCode }}
            </div>
          </div>
          <div class="research-card__top">
            <span class="tag">个股研报快照</span>
            <time>{{ formatSnapshotTime(report.createTime) }}</time>
          </div>
          <h2>{{ getReportTitle(report) }}</h2>
          <dl class="report-meta">
            <div>
              <dt>股票代码</dt>
              <dd>{{ report.stockCode || '--' }}</dd>
            </div>
            <div>
              <dt>报告年份</dt>
              <dd>{{ report.year || '--' }}</dd>
            </div>
          </dl>
          <p>{{ report.summary || '暂无摘要' }}</p>
          <footer>
            <button class="btn btn-primary" type="button" @click="openDetail(report)">查看详情</button>
            <RouterLink class="btn btn-muted" :to="`/stock/${report.stockCode}`">打开个股</RouterLink>
            <button class="btn btn-muted" type="button" @click="exportMarkdown(report)">导出 Markdown</button>
            <button class="btn btn-muted" type="button" @click="exportHtml(report)">导出 HTML</button>
          </footer>
        </article>
      </div>

      <div v-if="!store.reportsError && store.pagination.total" class="pagination">
        <button class="btn btn-muted" type="button" :disabled="activePage === 1" @click="goPage(activePage - 1)">
          上一页
        </button>
        <button
          v-for="page in pageButtons"
          :key="page"
          class="btn"
          :class="page === activePage ? 'btn-primary' : 'btn-muted'"
          type="button"
          @click="goPage(page)"
        >
          {{ page }}
        </button>
        <button class="btn btn-muted" type="button" :disabled="activePage === totalPages" @click="goPage(activePage + 1)">
          下一页
        </button>
      </div>
    </section>

    <div v-if="detailOpen" class="drawer-mask" @click.self="closeDetail">
      <aside class="detail-drawer" aria-label="研报详情">
        <header>
          <div>
            <p class="eyebrow">研报详情</p>
            <h2>{{ detailTitle }}</h2>
            <small>{{ detailMeta }}</small>
          </div>
          <button class="drawer-close" type="button" aria-label="关闭详情" @click="closeDetail">×</button>
        </header>

        <div v-if="store.detailLoading" class="loading-state">正在加载研报详情...</div>
        <div v-else-if="store.detailError" class="state-card state-card--error">
          <strong>详情加载失败</strong>
          <p>{{ store.detailError }}</p>
        </div>
        <template v-else-if="selectedReport">
          <div class="drawer-actions">
            <button class="btn btn-primary" type="button" @click="exportDetailMarkdown">导出 Markdown</button>
            <button class="btn btn-muted" type="button" @click="copySummary">复制摘要</button>
            <RouterLink class="btn btn-muted" :to="`/stock/${selectedReport.stockCode}`">返回个股</RouterLink>
            <button class="btn btn-muted" type="button" @click="showDataQuality = !showDataQuality">
              {{ showDataQuality ? '隐藏数据质量' : '查看数据质量' }}
            </button>
            <button class="btn btn-muted" type="button" @click="exportDetailHtml">导出 HTML</button>
            <button class="btn btn-muted" type="button" @click="printDetail">打印</button>
          </div>

          <section v-for="section in detailSections" :key="section.title" class="detail-section">
            <h3>{{ section.title }}</h3>
            <p>{{ section.content }}</p>
          </section>

          <section v-if="showDataQuality" class="detail-section">
            <h3>数据质量提示</h3>
            <ul class="quality-list">
              <li v-for="warning in dataQualityWarnings" :key="warning">{{ warning }}</li>
            </ul>
          </section>

          <section class="detail-section note-panel">
            <h3>观察池跟踪</h3>
            <div v-if="store.noteLoading" class="loading-state">正在同步观察池备注...</div>
            <template v-else>
              <label>
                <span>研究状态</span>
                <select v-model="noteDraft.researchStatus">
                  <option value="watching">跟踪中</option>
                  <option value="validating">待验证</option>
                  <option value="archived">已归档</option>
                </select>
              </label>
              <label>
                <span>标签</span>
                <input v-model.trim="noteDraft.tags" type="text" placeholder="例如：白酒、现金流、长期跟踪" />
              </label>
              <label>
                <span>备注</span>
                <textarea v-model.trim="noteDraft.note" rows="4" placeholder="记录需要复核的数据、后续跟踪问题或投资假设" />
              </label>
              <p v-if="store.noteError" class="note-error">{{ store.noteError }}</p>
              <button class="btn btn-primary" type="button" :disabled="store.noteSaving" @click="saveNote">
                {{ store.noteSaving ? '保存中...' : '保存观察池备注' }}
              </button>
            </template>
          </section>

          <section class="detail-section">
            <h3>原始 Markdown</h3>
            <pre>{{ selectedReport.reportMarkdown || '暂无 Markdown 快照' }}</pre>
          </section>
        </template>
      </aside>
    </div>
  </main>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import WorkspaceSidebar from '@/components/WorkspaceSidebar.vue'
import { useResearchReportStore } from '@/stores/research-report.js'
import { getReportShowcase } from '@/constants/report-showcase.js'
import { copyText } from '@/utils/download.js'
import { formatDateTime } from '@/utils/format.js'
import { notifyInfo, notifySuccess } from '@/utils/notify.js'

const PAGE_SIZE = 6

const route = useRoute()
const router = useRouter()
const store = useResearchReportStore()
const keywordInput = ref(store.filters.keyword)
const yearInput = ref(store.filters.year)
const sortInput = ref(store.filters.sort)
const recentOnlyInput = ref(store.filters.recentOnly)
const layoutMode = ref('grid')
const detailOpen = ref(false)
const showDataQuality = ref(false)
const noteDraft = reactive({
  tags: '',
  note: '',
  researchStatus: 'watching'
})

const visibleReports = computed(() => store.reports)
const activePage = computed(() => store.pagination.page || 1)
const totalPages = computed(() => Math.max(1, Math.ceil((store.pagination.total || 0) / PAGE_SIZE)))
const pageButtons = computed(() => {
  const total = totalPages.value
  const current = activePage.value
  const start = Math.max(1, Math.min(current - 2, total - 4))
  const end = Math.min(total, start + 4)
  return Array.from({ length: end - start + 1 }, (_, index) => start + index)
})
const reportWorkspaceBadge = computed(() => (store.pagination.total ? '持续归档中' : '等待首份快照'))
const activeSortLabel = computed(() => {
  switch (sortInput.value) {
    case 'created_asc':
      return '保存时间从旧到新'
    case 'year_desc':
      return '报告年份从新到旧'
    case 'year_asc':
      return '报告年份从旧到新'
    default:
      return '保存时间从新到旧'
  }
})
const activeFilterLabel = computed(() => {
  const parts = []
  if (keywordInput.value) {
    parts.push(`关键字：${keywordInput.value}`)
  }
  if (yearInput.value) {
    parts.push(`年份：${yearInput.value}`)
  }
  if (recentOnlyInput.value) {
    parts.push('最近 30 天')
  }
  return parts.length ? parts.join(' · ') : '全部报告'
})
const currentReportFocus = computed(() => {
  if (selectedReport.value?.stockName) {
    return `${selectedReport.value.stockName} ${selectedReport.value.year || ''} 年快照`
  }

  if (visibleReports.value[0]?.stockName) {
    return `${visibleReports.value[0].stockName} ${visibleReports.value[0].year || ''} 年快照`
  }

  return '当前没有已打开的重点研报'
})
const selectedReport = computed(() => store.selectedReport)
const detailTitle = computed(() => (selectedReport.value ? getReportTitle(selectedReport.value) : '研报详情'))
const detailMeta = computed(() => {
  if (!selectedReport.value) {
    return ''
  }

  return `${selectedReport.value.stockCode || '--'} · ${selectedReport.value.year || '--'} · ${formatSnapshotTime(selectedReport.value.createTime)}`
})
const detailSections = computed(() => {
  const report = selectedReport.value?.report || {}
  return [
    ['摘要', selectedReport.value?.summary || report.summary],
    ['公司概况', report.companyProfile],
    ['财务亮点', report.financialHighlights],
    ['成长分析', report.growthAnalysis],
    ['现金流分析', report.cashflowAnalysis],
    ['风险提示', report.riskSignals],
    ['AI 总结', report.aiConclusion]
  ].map(([title, content]) => ({ title, content: content || '暂无内容' }))
})
const dataQualityWarnings = computed(() => {
  const warnings = selectedReport.value?.report?.dataQualityWarnings
  return Array.isArray(warnings) && warnings.length ? warnings : ['当前快照暂无额外数据质量提示。']
})

watch(
  () => store.researchNote,
  (note) => {
    noteDraft.tags = note?.tags || ''
    noteDraft.note = note?.note || ''
    noteDraft.researchStatus = note?.researchStatus || 'watching'
  },
  { deep: true, immediate: true }
)

function reportQuery(page = 1) {
  return {
    page,
    size: PAGE_SIZE,
    keyword: keywordInput.value,
    year: yearInput.value,
    sort: sortInput.value,
    recentOnly: recentOnlyInput.value
  }
}

function fetchReports(page = 1) {
  return store.fetchReports(reportQuery(page))
}

function applyFilters() {
  fetchReports(1).catch(() => {})
}

function resetFilters() {
  keywordInput.value = ''
  yearInput.value = ''
  sortInput.value = 'created_desc'
  recentOnlyInput.value = false
  fetchReports(1).catch(() => {})
}

function reloadReports() {
  fetchReports(activePage.value).catch(() => {})
}

function goPage(page) {
  const nextPage = Math.min(Math.max(page, 1), totalPages.value)
  fetchReports(nextPage).catch(() => {})
}

function toggleLayout() {
  layoutMode.value = layoutMode.value === 'grid' ? 'list' : 'grid'
}

function getReportTitle(report) {
  const stockName = report.stockName || report.stockCode || '未命名标的'
  const stockCode = report.stockCode ? `（${report.stockCode}）` : ''
  const year = report.year ? `${report.year} 年` : ''
  return `${stockName}${stockCode}${year}研究报告`
}

function formatSnapshotTime(value) {
  return formatDateTime(value) || '--'
}

function snapshotMeta(report) {
  return {
    stockCode: report.stockCode,
    stockName: report.stockName,
    year: report.year,
    reportMarkdown: report.reportMarkdown
  }
}

function exportMarkdown(report) {
  store.exportMarkdown(report.report, snapshotMeta(report))
  notifySuccess('Markdown 研报已开始下载')
}

function exportHtml(report) {
  store.exportPrintHtml(report.report, snapshotMeta(report))
  notifySuccess('HTML 文件已开始下载')
}

function exportCurrentPage() {
  if (!visibleReports.value.length) {
    notifyInfo('当前页没有可导出的研报快照')
    return
  }

  store.exportReportList(visibleReports.value, {
    page: activePage.value,
    keyword: keywordInput.value,
    year: yearInput.value,
    recentOnly: recentOnlyInput.value
  })
  notifySuccess('当前页研报快照已开始下载')
}

function syncDetailQuery(id) {
  router.replace({
    query: {
      ...route.query,
      id: String(id)
    }
  })
}

function clearDetailQuery() {
  const nextQuery = { ...route.query }
  delete nextQuery.id
  router.replace({ query: nextQuery })
}

function openDetail(report) {
  openDetailById(report.id, true).catch(() => {})
}

async function openDetailById(id, syncRoute = false) {
  detailOpen.value = true
  showDataQuality.value = false
  store.clearSelectedReport()

  if (syncRoute) {
    syncDetailQuery(id)
  }

  await store.fetchReportDetail(id)
}

function closeDetail() {
  detailOpen.value = false
  store.clearSelectedReport()
  clearDetailQuery()
}

async function copySummary() {
  const text = selectedReport.value?.summary || selectedReport.value?.report?.summary || ''
  if (!text) {
    notifyInfo('当前研报暂无可复制摘要')
    return
  }

  const ok = await copyText(text)
  notifyInfo(ok ? '研报摘要已复制' : '复制失败，请手动选择摘要')
}

async function saveNote() {
  if (!selectedReport.value?.stockCode) {
    return
  }

  await store.saveResearchNote({
    stockCode: selectedReport.value.stockCode,
    tags: noteDraft.tags,
    note: noteDraft.note,
    researchStatus: noteDraft.researchStatus
  })
  notifySuccess('观察池备注已保存')
}

function exportDetailMarkdown() {
  if (!selectedReport.value) {
    return
  }

  store.exportSnapshotMarkdown(selectedReport.value)
  notifySuccess('Markdown 研报已开始下载')
}

function exportDetailHtml() {
  if (!selectedReport.value) {
    return
  }

  store.exportPrintHtml(selectedReport.value.report, snapshotMeta(selectedReport.value))
  notifySuccess('HTML 文件已开始下载')
}

function printDetail() {
  if (!selectedReport.value) {
    return
  }

  store.printCurrentReport(selectedReport.value.report, snapshotMeta(selectedReport.value))
}

onMounted(async () => {
  await fetchReports(1).catch(() => {})

  const initialId = Number(route.query.id)
  if (Number.isFinite(initialId) && initialId > 0) {
    openDetailById(initialId).catch(() => {})
  }
})
</script>

<style scoped>
.reports-content {
  min-width: 0;
}

.reports-head {
  display: flex;
  justify-content: space-between;
  gap: 28px;
  align-items: start;
  margin-bottom: 26px;
}

.eyebrow {
  margin: 0 0 8px;
  color: var(--color-primary);
  font-size: 13px;
  font-weight: 800;
}

.reports-head h1 {
  max-width: 760px;
  margin: 0;
  font-size: 34px;
  line-height: 1.25;
}

.reports-head p:last-child {
  color: var(--color-text-secondary);
  font-size: 16px;
}

.reports-actions,
.filter-actions,
.drawer-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.filter-bar {
  display: grid;
  grid-template-columns: minmax(220px, 1fr) 150px 190px auto;
  gap: 14px;
  align-items: end;
  margin-bottom: 18px;
  padding: 20px;
  border: 1px solid var(--color-border-light);
  background: #fff;
  box-shadow: var(--shadow-card);
}

.filter-bar label,
.note-panel label {
  display: grid;
  gap: 8px;
}

.filter-bar span,
.note-panel span {
  color: var(--color-text-secondary);
  font-size: 12px;
  font-weight: 700;
}

.filter-bar input,
.filter-bar select,
.note-panel input,
.note-panel select,
.note-panel textarea {
  width: 100%;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  padding: 11px 12px;
  background: #fff;
  color: var(--color-text-primary);
}

.quick-filter {
  display: flex !important;
  gap: 8px;
  align-items: center;
  color: var(--color-text-secondary);
  font-size: 13px;
  font-weight: 700;
}

.quick-filter input {
  width: auto;
}

.result-summary {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 22px;
  color: var(--color-text-secondary);
  font-size: 13px;
}

.report-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 22px;
}

.report-list {
  display: grid;
  gap: 18px;
}

.state-card {
  display: grid;
  gap: 12px;
  padding: 34px;
  border: 1px dashed var(--color-border);
  background: #f7f9fb;
  color: var(--color-text-secondary);
}

.state-card strong {
  color: var(--color-text-primary);
  font-size: 18px;
}

.state-card .btn {
  justify-self: start;
}

.state-card--error {
  border-color: rgba(181, 24, 34, 0.28);
  background: #fff8f8;
}

.research-card {
  display: grid;
  gap: 18px;
  min-height: 292px;
  padding: 24px;
  border-left: 4px solid var(--color-primary);
}

.research-card__cover {
  aspect-ratio: 16 / 9;
  overflow: hidden;
  border-radius: 10px;
  background: var(--color-surface-container, #eef2f6);
}

.research-card__cover-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.research-card__cover-placeholder {
  width: 100%;
  height: 100%;
  display: grid;
  place-items: center;
  font-size: 18px;
  font-weight: 700;
  color: var(--color-text-secondary);
  background: linear-gradient(135deg, #dde8f5 0%, #c8d8ed 100%);
}

.research-card:nth-child(2n) {
  border-left-color: var(--color-tertiary);
}

.research-card__top,
.research-card footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: var(--color-text-secondary);
}

.research-card h2 {
  margin: 0;
  font-size: 20px;
  line-height: 1.45;
}

.research-card p {
  min-height: 76px;
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.75;
}

.report-meta {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin: 0;
}

.report-meta div {
  padding: 10px 12px;
  background: #f3f5f8;
}

.report-meta dt {
  color: var(--color-text-secondary);
  font-size: 12px;
}

.report-meta dd {
  margin: 4px 0 0;
  font-weight: 800;
}

.research-card footer {
  flex-wrap: wrap;
  justify-content: flex-start;
  margin-top: auto;
  padding-top: 16px;
  border-top: 1px solid var(--color-border-light);
}

.pagination {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin-top: 42px;
}

.drawer-mask {
  position: fixed;
  inset: 0;
  z-index: 50;
  display: flex;
  justify-content: flex-end;
  background: rgba(16, 24, 40, 0.42);
}

.detail-drawer {
  width: min(780px, 100%);
  height: 100%;
  overflow: auto;
  padding: 28px;
  background: #fff;
  box-shadow: var(--shadow-float);
}

.detail-drawer header {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 22px;
}

.detail-drawer h2 {
  margin: 0 0 8px;
  font-size: 26px;
}

.detail-drawer small {
  color: var(--color-text-secondary);
}

.drawer-close {
  width: 38px;
  height: 38px;
  border: 1px solid var(--color-border);
  border-radius: 8px;
  background: #fff;
  color: var(--color-text-primary);
  font-size: 24px;
  line-height: 1;
}

.detail-section {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--color-border-light);
}

.detail-section h3 {
  margin: 0 0 10px;
  font-size: 18px;
}

.detail-section p {
  margin: 0;
  color: var(--color-text-secondary);
  line-height: 1.8;
  white-space: pre-wrap;
}

.detail-section pre {
  max-height: 360px;
  overflow: auto;
  margin: 0;
  padding: 18px;
  background: #f7f9fb;
  color: var(--color-text-primary);
  line-height: 1.7;
  white-space: pre-wrap;
}

.quality-list {
  display: grid;
  gap: 8px;
  margin: 0;
  padding-left: 20px;
  color: var(--color-text-secondary);
  line-height: 1.7;
}

.note-panel {
  display: grid;
  gap: 14px;
}

.note-error {
  margin: 0;
  color: var(--color-danger);
}

@media (max-width: 1180px) {
  .report-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-bar {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 780px) {
  .reports-head,
  .reports-actions,
  .filter-actions {
    flex-direction: column;
  }

  .filter-bar,
  .report-grid,
  .report-meta {
    grid-template-columns: 1fr;
  }

  .detail-drawer {
    padding: 22px;
  }
}
</style>
