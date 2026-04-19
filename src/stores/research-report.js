import { defineStore } from 'pinia'
import {
  getResearchReport,
  getResearchReports,
  getResearchReportSnapshot,
  saveResearchReport
} from '@/api/research.js'
import {
  getResearchNote as getResearchNoteRequest,
  saveResearchNote as saveResearchNoteRequest
} from '@/api/user.js'
import { downloadText } from '@/utils/download.js'
import { formatDateTime } from '@/utils/format.js'

const DEFAULT_SORT = 'created_desc'

function normalizeReportSnapshot(snapshot) {
  if (!snapshot) {
    return null
  }

  return {
    ...snapshot,
    id: snapshot.id,
    stockCode: snapshot.stockCode || '',
    stockName: snapshot.stockName || '',
    year: snapshot.year || '',
    summary: snapshot.summary || '',
    reportMarkdown: snapshot.reportMarkdown || '',
    createTime: snapshot.createTime || '',
    updateTime: snapshot.updateTime || snapshot.createTime || '',
    title: snapshot.title || reportTitle(snapshot)
  }
}

function normalizeReports(result, fallbackPage = 1, fallbackSize = 10) {
  return {
    records: Array.isArray(result?.records) ? result.records.map(normalizeReportSnapshot) : [],
    total: Number(result?.total || 0),
    page: Number(result?.page || fallbackPage),
    size: Number(result?.size || fallbackSize)
  }
}

function normalizeReportDetail(detail) {
  if (!detail) {
    return null
  }

  return {
    ...normalizeReportSnapshot(detail),
    report: detail.report || null
  }
}

function normalizeResearchNote(note, stockCode = '') {
  return {
    stockCode: note?.stockCode || stockCode,
    tags: note?.tags || '',
    note: note?.note || '',
    researchStatus: note?.researchStatus || 'watching',
    createTime: note?.createTime || '',
    updateTime: note?.updateTime || ''
  }
}

function reportTitle(meta = {}) {
  const stockName = meta.stockName || meta.stockCode || '未命名标的'
  const stockCode = meta.stockCode ? `（${meta.stockCode}）` : ''
  const year = meta.year ? `${meta.year} 年` : ''
  return `${stockName}${stockCode}${year}研究报告`
}

function sectionsFromReport(report = {}) {
  const blocks = Array.isArray(report.aiAnalysisBlocks) ? report.aiAnalysisBlocks : []
  const sections = blocks.length
    ? blocks.map((block) => [block.title || '未命名章节', block.content || '暂无内容'])
    : [
        ['摘要', report.summary || '暂无摘要'],
        ['公司概况', report.companyProfile || '暂无公司概况'],
        ['财务亮点', report.financialHighlights || '暂无财务亮点'],
        ['成长分析', report.growthAnalysis || '暂无成长分析'],
        ['现金流分析', report.cashflowAnalysis || '暂无现金流分析'],
        ['风险提示', report.riskSignals || '暂无风险提示'],
        ['AI 总结', report.aiConclusion || '暂无 AI 总结']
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
    `# ${reportTitle({ stockName, stockCode, year })}`,
    ...sectionsFromReport(report).map(([title, content]) => `## ${title}\n${content}`)
  ].join('\n\n')
}

function markdownFromSnapshot(snapshot = {}) {
  if (snapshot.reportMarkdown) {
    return snapshot.reportMarkdown
  }

  if (snapshot.report) {
    return markdownFromReport(snapshot.stockName, snapshot.stockCode, snapshot.year, snapshot.report)
  }

  return `# ${reportTitle(snapshot)}\n\n## 摘要\n${snapshot.summary || '暂无摘要'}`
}

function escapeHtml(value) {
  return String(value || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
}

function printHtmlShell(title, body) {
  return `<!doctype html>
<html lang="zh-CN">
  <head>
    <meta charset="UTF-8" />
    <title>${escapeHtml(title)}</title>
    <style>
      body { font-family: 'Segoe UI', 'PingFang SC', sans-serif; margin: 40px auto; max-width: 900px; color: #172033; }
      h1 { font-size: 30px; margin-bottom: 8px; }
      h2 { margin-top: 28px; font-size: 20px; }
      p { line-height: 1.8; color: #344054; }
      pre { white-space: pre-wrap; line-height: 1.8; background: #f8fafc; padding: 24px; border-radius: 8px; }
      .meta { color: #667085; margin-bottom: 24px; }
      @media print { body { margin: 0; max-width: none; } }
    </style>
  </head>
  <body>
    <h1>${escapeHtml(title)}</h1>
    <p class="meta">导出时间：${escapeHtml(formatDateTime(new Date()))}</p>
    ${body}
  </body>
</html>`
}

function htmlFromReport(stockName, stockCode, year, report) {
  const sectionHtml = sectionsFromReport(report)
    .map(
      ([title, content]) =>
        `<section><h2>${escapeHtml(title)}</h2><p>${escapeHtml(content).replace(/\n/g, '<br />')}</p></section>`
    )
    .join('')

  return printHtmlShell(reportTitle({ stockName, stockCode, year }), sectionHtml)
}

function htmlFromMarkdown(stockName, stockCode, year, markdown) {
  return printHtmlShell(
    reportTitle({ stockName, stockCode, year }),
    `<pre>${escapeHtml(markdown)}</pre>`
  )
}

function safeFileName(value) {
  return String(value || '研究报告')
    .replace(/[\\/:*?"<>|]/g, '_')
    .replace(/\s+/g, '_')
}

function exportFileName(meta = {}, ext = 'md') {
  return `${safeFileName(reportTitle(meta))}.${ext}`
}

function buildReportQuery(options = {}, pagination = { page: 1, size: 10 }, filters = {}) {
  const page = Number(options.page || pagination.page || 1)
  const size = Number(options.size || pagination.size || 10)

  for (const key of ['keyword', 'year', 'sort', 'recentOnly']) {
    if (Object.prototype.hasOwnProperty.call(options, key)) {
      filters[key] = options[key] || (key === 'sort' ? DEFAULT_SORT : '')
    }
  }

  const keyword = String(filters.keyword || '').trim()
  const year = String(filters.year || '').trim()
  const sort = filters.sort || DEFAULT_SORT
  const params = { page, size, sort }

  if (keyword) {
    params.keyword = keyword
  }
  if (year) {
    params.year = year
  }
  if (filters.recentOnly) {
    params.recentDays = 30
  }

  return params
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
    researchNote: normalizeResearchNote(null),
    noteLoading: false,
    noteSaving: false,
    noteError: '',
    pagination: {
      total: 0,
      page: 1,
      size: 10
    },
    filters: {
      keyword: '',
      year: '',
      sort: DEFAULT_SORT,
      recentOnly: false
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
      const params = buildReportQuery(options, this.pagination, this.filters)

      this.reportsLoading = true
      this.reportsError = ''

      try {
        const result = normalizeReports(await getResearchReports(params), params.page, params.size)
        this.reports = result.records
        this.pagination = {
          total: result.total,
          page: result.page,
          size: result.size
        }
        return this.reports
      } catch (error) {
        this.reports = []
        this.reportsError = error?.message || '研报快照加载失败'
        throw error
      } finally {
        this.reportsLoading = false
      }
    },

    updateReportFilter(key, value) {
      this.filters[key] = value || (key === 'sort' ? DEFAULT_SORT : '')
    },

    clearSelectedReport() {
      this.selectedReport = null
      this.detailError = ''
      this.researchNote = normalizeResearchNote(null)
      this.noteError = ''
    },

    async fetchReportDetail(id) {
      this.detailLoading = true
      this.detailError = ''

      try {
        this.selectedReport = normalizeReportDetail(await getResearchReportSnapshot(id))
        if (this.selectedReport?.stockCode) {
          this.fetchResearchNote(this.selectedReport.stockCode).catch(() => {})
        }
        return this.selectedReport
      } catch (error) {
        this.selectedReport = null
        this.detailError = error?.message || '研报详情加载失败'
        throw error
      } finally {
        this.detailLoading = false
      }
    },

    async fetchResearchNote(stockCode) {
      this.noteLoading = true
      this.noteError = ''

      try {
        this.researchNote = normalizeResearchNote(await getResearchNoteRequest(stockCode), stockCode)
        return this.researchNote
      } catch (error) {
        this.researchNote = normalizeResearchNote(null, stockCode)
        this.noteError = error?.message || '研究笔记加载失败'
        throw error
      } finally {
        this.noteLoading = false
      }
    },

    async saveResearchNote(payload) {
      const target = normalizeResearchNote(payload, payload?.stockCode || this.researchNote.stockCode)
      this.noteSaving = true
      this.noteError = ''

      try {
        await saveResearchNoteRequest(target)
        this.researchNote = target
        return target
      } catch (error) {
        this.noteError = error?.message || '研究笔记保存失败'
        throw error
      } finally {
        this.noteSaving = false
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

      downloadText(
        exportFileName(
          {
            stockName: meta.stockName || this.currentName || meta.stockCode,
            stockCode: meta.stockCode || this.currentCode,
            year: meta.year || this.currentYear
          },
          'md'
        ),
        content,
        'text/markdown;charset=utf-8'
      )
      return content
    },

    exportSnapshotMarkdown(snapshot) {
      const content = markdownFromSnapshot(snapshot)
      downloadText(exportFileName(snapshot, 'md'), content, 'text/markdown;charset=utf-8')
      return content
    },

    exportReportList(reports, meta = {}) {
      const rows = Array.isArray(reports) ? reports : []
      const title = meta.year
        ? `我的研报快照_${meta.year}_第${meta.page || 1}页`
        : `我的研报快照_第${meta.page || 1}页`
      const content = [
        `# ${title}`,
        meta.keyword ? `关键字：${meta.keyword}` : '',
        meta.recentOnly ? '范围：最近 30 天' : '',
        ...rows.map(
          (report) =>
            `## ${reportTitle(report)}\n\n保存时间：${formatDateTime(report.createTime) || '--'}\n\n${report.summary || '暂无摘要'}`
        )
      ]
        .filter(Boolean)
        .join('\n\n')

      downloadText(`${safeFileName(title)}.md`, content, 'text/markdown;charset=utf-8')
      return content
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

      downloadText(
        exportFileName(
          {
            stockName: meta.stockName || this.currentName || meta.stockCode,
            stockCode: meta.stockCode || this.currentCode,
            year: meta.year || this.currentYear
          },
          'html'
        ),
        html,
        'text/html;charset=utf-8'
      )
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
