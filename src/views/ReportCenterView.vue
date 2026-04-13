<template>
  <div class="page-container page-shell report-center-view">
    <section class="page-hero">
      <div class="page-hero__content">
        <span class="pill-badge">研究报告中心</span>
        <h1>集中查看你保存过的结构化研究报告快照，并继续导出或打印。</h1>
        <p>每份快照都来自详情页的一键生成流程，适合沉淀毕业项目里的研究闭环。</p>
      </div>
    </section>

    <section class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">报告列表</h2>
          <p class="section-subtitle">支持按股票代码、名称或摘要检索，并导出 Markdown 与打印友好 HTML。</p>
        </div>
      </div>

      <form class="report-filter" @submit.prevent="searchReports">
        <input
          :value="reportStore.filters.keyword"
          class="surface-input"
          type="text"
          placeholder="搜索股票代码、名称或摘要"
          @input="reportStore.updateReportFilter('keyword', $event.target.value)"
        />
        <button class="primary-btn" type="submit">检索报告</button>
        <button class="ghost-btn" type="button" @click="resetSearch">重置</button>
      </form>

      <div v-if="reportStore.reportsLoading" class="status-block">正在加载报告中心...</div>
      <div v-else-if="reportStore.reportsError" class="status-block error">{{ reportStore.reportsError }}</div>
      <div v-else-if="!reportStore.reports.length" class="empty-state-card">
        <strong>还没有保存过报告</strong>
        <p>先去个股详情页生成并保存一份研究报告，这里就会形成你的报告历史。</p>
      </div>
      <div v-else class="report-grid">
        <article v-for="report in reportStore.reports" :key="report.id" class="report-card interactive-card">
          <div>
            <strong>{{ report.stockName }}</strong>
            <p>{{ formatStockSymbol(report.stockCode) }} · {{ report.year }} 年</p>
          </div>
          <p class="report-summary">{{ report.summary }}</p>
          <div class="report-meta">
            <span>保存时间：{{ formatDateTime(report.createTime) }}</span>
          </div>
          <div class="report-actions">
            <button class="ghost-btn" type="button" @click="previewReport(report)">查看快照</button>
            <button class="ghost-btn" type="button" @click="goToDetail(report.stockCode)">回到详情</button>
            <button class="ghost-btn" type="button" @click="exportMarkdown(report)">导出 Markdown</button>
            <button class="soft-btn" type="button" @click="exportHtml(report)">导出 HTML</button>
          </div>
        </article>
      </div>

      <div v-if="reportStore.pagination.total > reportStore.pagination.size" class="pagination-bar">
        <button
          class="ghost-btn"
          type="button"
          :disabled="reportStore.pagination.page <= 1"
          @click="changePage(reportStore.pagination.page - 1)"
        >
          上一页
        </button>
        <span>
          第 {{ reportStore.pagination.page }} 页，共 {{ reportStore.pagination.total }} 条
        </span>
        <button
          class="ghost-btn"
          type="button"
          :disabled="reportStore.pagination.page * reportStore.pagination.size >= reportStore.pagination.total"
          @click="changePage(reportStore.pagination.page + 1)"
        >
          下一页
        </button>
      </div>
    </section>

    <section v-if="reportStore.selectedReport || reportStore.detailLoading || reportStore.detailError" class="card">
      <div class="section-header">
        <div>
          <h2 class="section-title">快照详情</h2>
          <p class="section-subtitle">查看保存时的完整结构化报告内容。</p>
        </div>
        <div v-if="reportStore.selectedReport" class="report-actions">
          <button class="ghost-btn" type="button" @click="exportMarkdown(reportStore.selectedReport)">
            导出 Markdown
          </button>
          <button class="soft-btn" type="button" @click="exportHtml(reportStore.selectedReport)">
            导出 HTML
          </button>
        </div>
      </div>

      <div v-if="reportStore.detailLoading" class="status-block">正在加载报告快照...</div>
      <div v-else-if="reportStore.detailError" class="status-block error">{{ reportStore.detailError }}</div>
      <article v-else-if="reportStore.selectedReport" class="snapshot-detail">
        <header>
          <strong>{{ reportStore.selectedReport.stockName }}</strong>
          <span>{{ formatStockSymbol(reportStore.selectedReport.stockCode) }} · {{ reportStore.selectedReport.year }} 年</span>
        </header>
        <section v-for="section in selectedSections" :key="section.title" class="snapshot-section">
          <h3>{{ section.title }}</h3>
          <p>{{ section.content }}</p>
        </section>
      </article>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useResearchReportStore } from '@/stores/research-report.js'
import { formatDateTime, formatStockSymbol } from '@/utils/format.js'

const router = useRouter()
const reportStore = useResearchReportStore()
const selectedSections = computed(() => {
  const report = reportStore.selectedReport?.report || {}
  const blocks = Array.isArray(report.aiAnalysisBlocks) ? report.aiAnalysisBlocks : []
  const sections = blocks.length
    ? blocks.map((block) => [block.title, block.content])
    : [
        ['摘要', report.summary],
        ['公司概况', report.companyProfile],
        ['财务亮点', report.financialHighlights],
        ['成长性分析', report.growthAnalysis],
        ['现金流分析', report.cashflowAnalysis],
        ['风险提示', report.riskSignals],
        ['AI 总结', report.aiConclusion]
      ]

  if (report.factorScorecard?.factorScore != null) {
    sections.push(['因子评分', `综合因子 ${Number(report.factorScorecard.factorScore).toFixed(1)}`])
  }

  if (Array.isArray(report.dataQualityWarnings) && report.dataQualityWarnings.length) {
    sections.push(['数据质量', report.dataQualityWarnings.join('；')])
  }

  return sections.map(([title, content]) => ({ title, content: content || '暂无内容' }))
})

function goToDetail(code) {
  router.push(`/stock/${code}`)
}

function exportMarkdown(report) {
  reportStore.exportMarkdown(
    report.report,
    {
      stockCode: report.stockCode,
      stockName: report.stockName,
      year: report.year,
      reportMarkdown: report.reportMarkdown
    }
  )
}

function exportHtml(report) {
  reportStore.exportPrintHtml(report.report, {
    stockCode: report.stockCode,
    stockName: report.stockName,
    year: report.year,
    reportMarkdown: report.reportMarkdown
  })
}

function previewReport(report) {
  reportStore.fetchReportDetail(report.id).catch(() => {})
}

function changePage(page) {
  reportStore.fetchReports({ page }).catch(() => {})
}

function searchReports() {
  reportStore.fetchReports({ page: 1 }).catch(() => {})
}

function resetSearch() {
  reportStore.updateReportFilter('keyword', '')
  reportStore.fetchReports({ page: 1, keyword: '' }).catch(() => {})
}

onMounted(() => {
  reportStore.fetchReports().catch(() => {})
})
</script>

<style scoped>
.report-center-view {
  gap: 22px;
}

.report-grid {
  display: grid;
  gap: 16px;
}

.report-card {
  display: grid;
  gap: 14px;
}

.report-card p {
  color: var(--color-text-secondary);
}

.report-summary {
  color: var(--color-text-primary);
  line-height: 1.8;
}

.report-meta,
.report-actions,
.pagination-bar,
.report-filter {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}

.report-filter {
  margin-bottom: 18px;
}

.report-filter .surface-input {
  flex: 1;
  min-width: 240px;
}

.snapshot-detail {
  display: grid;
  gap: 18px;
}

.snapshot-detail header {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
  color: var(--color-text-secondary);
}

.snapshot-detail header strong {
  color: var(--color-text-primary);
  font-size: 1.2rem;
}

.snapshot-section {
  display: grid;
  gap: 8px;
  padding: 16px;
  border: 1px solid var(--color-border);
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
}

.snapshot-section h3 {
  font-size: 1rem;
}

.snapshot-section p {
  color: var(--color-text-secondary);
  line-height: 1.8;
}

.pagination-bar {
  justify-content: space-between;
  margin-top: 18px;
}

@media (max-width: 768px) {
  .pagination-bar {
    justify-content: flex-start;
  }
}
</style>
