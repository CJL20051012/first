import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import DetailView from '../DetailView.vue'

const routeMock = { params: { code: '600519' } }
const pushMock = vi.fn()
const loadDetailMock = vi.fn(() => Promise.resolve())
const toggleFavoriteMock = vi.fn()
const fetchAIMock = vi.fn()
const generateReportMock = vi.fn()
const saveReportMock = vi.fn()
const exportMarkdownReportMock = vi.fn()
const exportPrintHtmlMock = vi.fn()
const printResearchReportMock = vi.fn()

vi.mock('vue-router', () => ({
  useRoute: () => routeMock,
  useRouter: () => ({ push: pushMock })
}))

vi.mock('../../composables/useStockDetail.js', () => ({
  useStockDetail: () => ({
    aiContent: { value: 'AI 摘要' },
    aiLoading: { value: false },
    aiError: { value: '' },
    currentFinancial: {
      value: {
        revenue: 1505,
        netProfit: 747,
        grossMargin: 0.925,
        roe: 0.312,
        debtRatio: 0.228,
        operatingCashFlow: 845.67,
        yoyRevenue: 0.18,
        yoyNetProfit: 0.191
      }
    },
    favoriteFeedback: { value: '' },
    isFavorited: { value: false },
    loadDetail: loadDetailMock,
    toggleFavorite: toggleFavoriteMock,
    fetchAI: fetchAIMock,
    generateResearchReport: generateReportMock,
    saveResearchReport: saveReportMock,
    exportMarkdownReport: exportMarkdownReportMock,
    exportPrintHtml: exportPrintHtmlMock,
    printResearchReport: printResearchReportMock,
    reportStore: {
      currentReport: null,
      currentCode: '',
      currentYear: null,
      reportLoading: false,
      reportError: ''
    }
  })
}))

vi.mock('../../components/FinancialTrendPanel.vue', () => ({
  default: { template: '<div class="trend-panel-stub"></div>' }
}))
vi.mock('../../components/FinancialTablePanel.vue', () => ({
  default: { template: '<div class="table-panel-stub"></div>' }
}))
vi.mock('../../components/StockSummaryPanel.vue', () => ({
  default: { template: '<div class="summary-panel-stub"></div>' }
}))
vi.mock('../../components/AIPanel.vue', () => ({
  default: { template: '<div class="ai-panel-stub"></div>' }
}))

import { useStockStore } from '../../stores/stock.js'

describe('DetailView', () => {
  let pinia

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    const stockStore = useStockStore()
    stockStore.currentStock = { name: '贵州茅台', code: '600519' }
    stockStore.financialTrend = [{ year: 2024, revenue: 1505, netProfit: 747 }]
    stockStore.financialDataByYear = { 2024: { revenue: 1505, netProfit: 747 } }
    stockStore.selectedYear = 2024
  })

  it('loads detail on mount', async () => {
    const wrapper = mount(DetailView, {
      global: { plugins: [pinia] }
    })
    await flushPromises()

    expect(loadDetailMock).toHaveBeenCalledWith('600519')
    expect(wrapper.text()).toContain('贵州茅台')
  })
})
