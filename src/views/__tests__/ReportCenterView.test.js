import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import ReportCenterView from '../ReportCenterView.vue'

const pushMock = vi.fn()
const fetchReportsMock = vi.fn(() => Promise.resolve())
const exportMarkdownMock = vi.fn()
const exportPrintHtmlMock = vi.fn()
const fullReport = {
  summary: '完整摘要',
  companyProfile: '公司概况',
  financialHighlights: '财务亮点',
  growthAnalysis: '成长性分析',
  cashflowAnalysis: '现金流分析',
  riskSignals: '风险提示',
  aiConclusion: 'AI 总结'
}

const reportStoreState = reactive({
  reports: [],
  reportsLoading: false,
  reportsError: '',
  selectedReport: null,
  detailLoading: false,
  detailError: '',
  pagination: { total: 1, page: 1, size: 10 },
  filters: { keyword: '' },
  fetchReports: fetchReportsMock,
  updateReportFilter: vi.fn((key, value) => {
    reportStoreState.filters[key] = value
  }),
  fetchReportDetail: vi.fn((id) => {
    reportStoreState.selectedReport = {
      id,
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      report: fullReport,
      reportMarkdown: '# 完整报告'
    }
    return Promise.resolve(reportStoreState.selectedReport)
  }),
  exportMarkdown: exportMarkdownMock,
  exportPrintHtml: exportPrintHtmlMock
})

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

vi.mock('@/stores/research-report.js', () => ({
  useResearchReportStore: () => reportStoreState
}))

describe('ReportCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    reportStoreState.reports = [
      {
        id: 1,
        stockCode: '600519',
        stockName: '贵州茅台',
        year: 2024,
        summary: '报告摘要',
        reportMarkdown: '# 报告摘要'
      }
    ]
    reportStoreState.selectedReport = null
    reportStoreState.reportsLoading = false
    reportStoreState.reportsError = ''
    reportStoreState.detailLoading = false
    reportStoreState.detailError = ''
    reportStoreState.filters.keyword = ''
  })

  it('renders saved reports and opens structured snapshot details', async () => {
    const wrapper = mount(ReportCenterView)
    await flushPromises()

    expect(fetchReportsMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('报告摘要')

    const previewButton = wrapper.findAll('button').find((button) => button.text() === '查看快照')
    await previewButton.trigger('click')
    await flushPromises()

    expect(reportStoreState.fetchReportDetail).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('完整摘要')
    expect(wrapper.text()).toContain('AI 总结')
  })

  it('keeps export actions wired to saved report metadata', async () => {
    const wrapper = mount(ReportCenterView)
    await flushPromises()

    const htmlButton = wrapper.findAll('button').find((button) => button.text() === '导出 HTML')
    await htmlButton.trigger('click')

    expect(exportPrintHtmlMock).toHaveBeenCalledWith(undefined, {
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      reportMarkdown: '# 报告摘要'
    })
  })
})
