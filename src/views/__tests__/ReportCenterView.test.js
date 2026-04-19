import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { reactive } from 'vue'
import ReportCenterView from '../ReportCenterView.vue'

const fetchReportsMock = vi.fn(() => Promise.resolve())
const fetchReportDetailMock = vi.fn((id) => {
  reportStoreState.selectedReport = {
    id,
    stockCode: '600519',
    stockName: '贵州茅台',
    year: 2024,
    summary: '报告摘要',
    reportMarkdown: '# 保存快照',
    createTime: '2024-05-22T10:20:00',
    report: {
      summary: '报告摘要',
      companyProfile: '公司概况',
      financialHighlights: '财务亮点',
      growthAnalysis: '成长分析',
      cashflowAnalysis: '现金流分析',
      riskSignals: '风险提示',
      aiConclusion: 'AI 总结',
      dataQualityWarnings: ['净利润来自年度报告，需结合最新公告复核']
    }
  }
  reportStoreState.researchNote = {
    stockCode: '600519',
    tags: '白酒',
    note: '跟踪现金流',
    researchStatus: 'validating'
  }
  return Promise.resolve(reportStoreState.selectedReport)
})
const clearSelectedReportMock = vi.fn(() => {
  reportStoreState.selectedReport = null
  reportStoreState.detailError = ''
  reportStoreState.researchNote = {
    stockCode: '',
    tags: '',
    note: '',
    researchStatus: 'watching'
  }
})
const exportMarkdownMock = vi.fn()
const exportPrintHtmlMock = vi.fn()
const exportSnapshotMarkdownMock = vi.fn()
const exportReportListMock = vi.fn()
const printCurrentReportMock = vi.fn()
const saveResearchNoteMock = vi.fn((payload) => {
  reportStoreState.researchNote = { ...payload }
  return Promise.resolve(payload)
})
const routerReplaceMock = vi.fn(() => Promise.resolve())
const routeState = reactive({ query: {} })

const reportStoreState = reactive({
  reports: [],
  reportsLoading: false,
  reportsError: '',
  selectedReport: null,
  detailLoading: false,
  detailError: '',
  researchNote: {
    stockCode: '',
    tags: '',
    note: '',
    researchStatus: 'watching'
  },
  noteLoading: false,
  noteSaving: false,
  noteError: '',
  pagination: {
    total: 0,
    page: 1,
    size: 6
  },
  filters: {
    keyword: '',
    year: '',
    sort: 'created_desc',
    recentOnly: false
  },
  fetchReports: fetchReportsMock,
  fetchReportDetail: fetchReportDetailMock,
  clearSelectedReport: clearSelectedReportMock,
  exportMarkdown: exportMarkdownMock,
  exportPrintHtml: exportPrintHtmlMock,
  exportSnapshotMarkdown: exportSnapshotMarkdownMock,
  exportReportList: exportReportListMock,
  printCurrentReport: printCurrentReportMock,
  saveResearchNote: saveResearchNoteMock
})

vi.mock('@/stores/research-report.js', () => ({
  useResearchReportStore: () => reportStoreState
}))

vi.mock('@/utils/download.js', () => ({
  copyText: vi.fn(() => Promise.resolve(true))
}))

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: vi.fn(),
  notifySuccess: vi.fn()
}))

vi.mock('vue-router', async () => {
  const actual = await vi.importActual('vue-router')
  return {
    ...actual,
    useRoute: () => routeState,
    useRouter: () => ({ replace: routerReplaceMock })
  }
})

function mountView() {
  return mount(ReportCenterView, {
    global: {
      plugins: [createPinia()],
      stubs: {
        WorkspaceSidebar: { template: '<aside data-test="sidebar" />' },
        RouterLink: {
          props: ['to'],
          template: '<a :data-to="to"><slot /></a>'
        }
      }
    }
  })
}

function buttonByText(wrapper, text) {
  return wrapper.findAll('button').find((button) => button.text() === text)
}

describe('ReportCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routeState.query = {}
    reportStoreState.reports = [
      {
        id: 1,
        stockCode: '600519',
        stockName: '贵州茅台',
        year: 2024,
        summary: '报告摘要',
        reportMarkdown: '# 保存快照',
        createTime: '2024-05-22T10:20:00'
      }
    ]
    reportStoreState.reportsLoading = false
    reportStoreState.reportsError = ''
    reportStoreState.selectedReport = null
    reportStoreState.detailLoading = false
    reportStoreState.detailError = ''
    reportStoreState.researchNote = {
      stockCode: '',
      tags: '',
      note: '',
      researchStatus: 'watching'
    }
    reportStoreState.noteLoading = false
    reportStoreState.noteSaving = false
    reportStoreState.noteError = ''
    reportStoreState.pagination = { total: 8, page: 1, size: 6 }
    reportStoreState.filters = {
      keyword: '',
      year: '',
      sort: 'created_desc',
      recentOnly: false
    }
  })

  it('renders saved report snapshots and submits filters', async () => {
    const wrapper = mountView()
    await flushPromises()

    expect(fetchReportsMock).toHaveBeenCalledWith({
      page: 1,
      size: 6,
      keyword: '',
      year: '',
      sort: 'created_desc',
      recentOnly: false
    })
    expect(wrapper.text()).toContain('我的研报快照')
    expect(wrapper.text()).toContain('导出本页')
    expect(wrapper.text()).toContain('贵州茅台（600519）2024 年研究报告')

    await wrapper.find('input[type="search"]').setValue('600519')
    await wrapper.find('input[type="number"]').setValue('2024')
    await wrapper.find('select').setValue('year_desc')
    await wrapper.find('input[type="checkbox"]').setValue(true)
    await wrapper.find('form').trigger('submit')

    expect(fetchReportsMock).toHaveBeenLastCalledWith({
      page: 1,
      size: 6,
      keyword: '600519',
      year: 2024,
      sort: 'year_desc',
      recentOnly: true
    })
  })

  it('opens report detail from deep-link query on mount', async () => {
    routeState.query = { id: '1' }

    const wrapper = mountView()
    await flushPromises()

    expect(fetchReportDetailMock).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('研报详情')
    expect(wrapper.text()).toContain('公司概况')
  })

  it('opens detail from list actions and syncs route query', async () => {
    const wrapper = mountView()
    await flushPromises()

    await buttonByText(wrapper, '查看详情').trigger('click')
    await flushPromises()

    expect(fetchReportDetailMock).toHaveBeenCalledWith(1)
    expect(routerReplaceMock).toHaveBeenCalledWith({
      query: { id: '1' }
    })
    expect(wrapper.text()).toContain('观察池跟踪')
  })

  it('saves observation note changes from the detail drawer', async () => {
    const wrapper = mountView()
    await flushPromises()

    await buttonByText(wrapper, '查看详情').trigger('click')
    await flushPromises()
    await wrapper.find('.note-panel select').setValue('archived')
    await wrapper.find('.note-panel input[type="text"]').setValue('白酒,长期')
    await wrapper.find('.note-panel textarea').setValue('复查渠道库存')
    await buttonByText(wrapper, '保存观察池备注').trigger('click')

    expect(saveResearchNoteMock).toHaveBeenCalledWith({
      stockCode: '600519',
      tags: '白酒,长期',
      note: '复查渠道库存',
      researchStatus: 'archived'
    })
  })
})
