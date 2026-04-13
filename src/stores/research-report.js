import { defineStore } from 'pinia'
import {
  getResearchReport,
  getResearchReports,
  getResearchReportSnapshot,
  saveResearchReport
} from '@/api/research.js'
import { formatDateTime } from '@/utils/format.js'

function normalizeReports(result, fallbackPage = 1, fallbackSize = 10) {
  return {
    records: Array.isArray(result?.records) ? result.records : [],
    total: Number(result?.total || 0),
    page: Number(result?.page || fallbackPage),
    size: Number(result?.size || fallbackSize)
  }
}

function sectionsFromReport(report) {
  const blocks = Array.isArray(report?.aiAnalysisBlocks) ? report.aiAnalysisBlocks : []
  const sections = blocks.length
    ? blocks.map((block) => [block.title, block.content || '暂无内容'])
    : [
    ['摘要', report?.summary || '暂无摘要'],
    ['公司概况', report?.companyProfile || '暂无公司概况'],
    ['财务亮点', report?.financialHighlights || '暂无财务亮点'],
    ['成长性分析', report?.growthAnalysis || '暂无成长性分析'],
    ['现金流分析', report?.cashflowAnalysis || '暂无现金流分析'],
    ['风险提示', report?.riskSignals || '暂无风险提示'],
    ['AI 总结', report?.aiConclusion || '暂无 AI 总结']
  ]

  if (report?.factorScorecard?.factorScore != null) {
    sections.push(['因子评分', `综合因子 ${Number(report.factorScorecard.factorScore).toFixed(1)}`])
  }

  if (Array.isArray(report?.dataQualityWarnings) && report.dataQualityWarnings.length) {
    sections.push(['数据质量', report.dataQualityWarnings.join('；')])
  }

  return sections
}

function markdownFromReport(stockName, stockCode, year, report) {
  return [
    `# ${stockName}（${stockCode}）${year} 研究报告`,
    ...sectionsFromReport(report).map(([title, content]) => `## ${title}\n${content}`)
  ].join('\n\n')
}

function htmlFromReport(stockName, stockCode, year, report) {
  const sectionHtml = sectionsFromReport(report)
    .map(
      ([title, content]) =>
        `<section><h2>${title}</h2><p>${String(content).replace(/\n/g, '<br />')}</p></section>`
    )
    .join('')

  return `<!doctype html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <title>${stockName} ${year} 研究报告</title>
    <style>
      body { font-family: 'Segoe UI', 'PingFang SC', sans-serif; margin: 40px auto; max-width: 900px; color: #172033; }
      h1 { font-size: 30px; margin-bottom: 8px; }
      h2 { margin-top: 28px; font-size: 20px; }
      p { line-height: 1.8; color: #344054; }
      .meta { color: #667085; margin-bottom: 24px; }
      @media print { body { margin: 0; max-width: none; } }
    </style>
  </head>
  <body>
    <h1>${stockName}（${stockCode}）${year} 研究报告</h1>
    <p class="meta">导出时间：${formatDateTime(new Date())}</p>
    ${sectionHtml}
  </body>
</html>`
}

function htmlFromMarkdown(stockName, stockCode, year, markdown) {
  return `<!doctype html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <title>${stockName} ${year} 研究报告</title>
    <style>
      body { font-family: 'Segoe UI', 'PingFang SC', sans-serif; margin: 40px auto; max-width: 900px; color: #172033; }
      h1 { font-size: 30px; margin-bottom: 8px; }
      pre { white-space: pre-wrap; line-height: 1.8; background: #f8fafc; padding: 24px; border-radius: 20px; }
      @media print { body { margin: 0; max-width: none; } }
    </style>
  </head>
  <body>
    <h1>${stockName}（${stockCode}）${year} 研究报告</h1>
    <pre>${markdown}</pre>
  </body>
</html>`
}

function downloadText(filename, content, type) {
  const blob = new Blob([content], { type })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  link.click()
  URL.revokeObjectURL(url)
}

export const useResearchReportStore = defineStore('researchReport', {
  state: () => ({
    currentReport: null,
    currentCode: '',
    currentName: '',
    currentYear: null,
    reportLoading: false,
    reportError: '',
    saveLoading: false,
    saveError: '',
    reports: [],
    reportsLoading: false,
    reportsError: '',
    selectedReport: null,
    detailLoading: false,
    detailError: '',
    pagination: {
      total: 0,
      page: 1,
      size: 10
    },
    filters: {
      keyword: ''
    }
  }),

  getters: {
    currentMarkdown: (state) =>
      state.currentReport && state.currentCode && state.currentYear
        ? markdownFromReport(
            state.currentName || state.currentCode,
            state.currentCode,
            state.currentYear,
            state.currentReport
          )
        : ''
  },

  actions: {
    async generateReport(stockCode, year, stockName = '') {
      this.reportLoading = true
      this.reportError = ''

      try {
        const report = await getResearchReport(stockCode, year)
        this.currentReport = report
        this.currentCode = stockCode
        this.currentName = stockName
        this.currentYear = year
        return report
      } catch (error) {
        this.currentReport = null
        this.reportError = error?.message || '研究报告生成失败'
        throw error
      } finally {
        this.reportLoading = false
      }
    },

    async saveCurrentReport() {
      if (!this.currentReport || !this.currentCode || !this.currentYear) {
        throw new Error('请先生成研究报告')
      }

      this.saveLoading = true
      this.saveError = ''

      try {
        await saveResearchReport({
          stockCode: this.currentCode,
          year: this.currentYear,
          report: this.currentReport
        })
      } catch (error) {
        this.saveError = error?.message || '研究报告保存失败'
        throw error
      } finally {
        this.saveLoading = false
      }
    },

    async fetchReports(options = {}) {
      const page = options.page || this.pagination.page
      const size = options.size || this.pagination.size
      const keyword = options.keyword ?? this.filters.keyword

      this.reportsLoading = true
      this.reportsError = ''

      try {
        const result = normalizeReports(await getResearchReports({ page, size, keyword }), page, size)
        this.reports = result.records
        this.pagination = {
          total: result.total,
          page: result.page,
          size: result.size
        }
        return this.reports
      } catch (error) {
        this.reports = []
        this.reportsError = error?.message || '报告中心加载失败'
        throw error
      } finally {
        this.reportsLoading = false
      }
    },

    updateReportFilter(key, value) {
      this.filters[key] = value
    },

    async fetchReportDetail(id) {
      this.detailLoading = true
      this.detailError = ''

      try {
        this.selectedReport = await getResearchReportSnapshot(id)
        return this.selectedReport
      } catch (error) {
        this.selectedReport = null
        this.detailError = error?.message || '报告快照详情加载失败'
        throw error
      } finally {
        this.detailLoading = false
      }
    },

    exportMarkdown(report, meta = {}) {
      const content =
        meta.reportMarkdown ||
        markdownFromReport(
          meta.stockName || this.currentName || meta.stockCode,
          meta.stockCode || this.currentCode,
          meta.year || this.currentYear,
          report || this.currentReport
        )
      const filename = `${meta.stockName || this.currentName || meta.stockCode}_${meta.year || this.currentYear}_研究报告.md`
      downloadText(filename, content, 'text/markdown;charset=utf-8')
    },

    exportPrintHtml(report, meta = {}) {
      const html = meta.reportMarkdown
        ? htmlFromMarkdown(
            meta.stockName || this.currentName || meta.stockCode,
            meta.stockCode || this.currentCode,
            meta.year || this.currentYear,
            meta.reportMarkdown
          )
        : htmlFromReport(
            meta.stockName || this.currentName || meta.stockCode,
            meta.stockCode || this.currentCode,
            meta.year || this.currentYear,
            report || this.currentReport
          )
      const filename = `${meta.stockName || this.currentName || meta.stockCode}_${meta.year || this.currentYear}_研究报告.html`
      downloadText(filename, html, 'text/html;charset=utf-8')
      return html
    },

    printCurrentReport(report, meta = {}) {
      const html = meta.reportMarkdown
        ? htmlFromMarkdown(
            meta.stockName || this.currentName || meta.stockCode,
            meta.stockCode || this.currentCode,
            meta.year || this.currentYear,
            meta.reportMarkdown
          )
        : htmlFromReport(
            meta.stockName || this.currentName || meta.stockCode,
            meta.stockCode || this.currentCode,
            meta.year || this.currentYear,
            report || this.currentReport
          )

      if (typeof window === 'undefined' || typeof window.open !== 'function') {
        return html
      }

      const printWindow = window.open('', '_blank', 'noopener,noreferrer')
      if (!printWindow) {
        return html
      }

      printWindow.document.open()
      printWindow.document.write(html)
      printWindow.document.close()
      printWindow.focus()
      printWindow.print()
      return html
    }
  }
})
