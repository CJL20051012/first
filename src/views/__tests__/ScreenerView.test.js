import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { reactive } from 'vue'
import ScreenerView from '../ScreenerView.vue'

const fetchResultsMock = vi.fn(() => Promise.resolve())
const screenerStoreState = reactive({
  filters: {
    keyword: '',
    industry: '',
    minRoe: '',
    maxDebtRatio: '',
    minYoyRevenue: '',
    minYoyNetProfit: '',
    minFactorScore: '',
    minPe: '',
    maxPe: '',
    market: '',
    sortBy: 'factorScore',
    order: 'desc',
    page: 1,
    size: 12
  },
  results: [],
  total: 0,
  loading: false,
  error: '',
  loaded: true,
  totalPages: 1,
  fetchResults: fetchResultsMock,
  updateFilter: vi.fn(),
  setPage: vi.fn(),
  resetFilters: vi.fn()
})

vi.mock('@/stores/screener.js', () => ({
  useScreenerStore: () => screenerStoreState
}))

describe('ScreenerView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    screenerStoreState.results = [
      {
        code: '600519',
        name: '贵州茅台',
        industry: '白酒',
        price: 1685.2,
        change: 1.24,
        pe: 28.45,
        roe: 31.2,
        yoyRevenue: 18.52,
        factorScore: 88
      }
    ]
    screenerStoreState.total = 1
    screenerStoreState.loading = false
    screenerStoreState.error = ''
    screenerStoreState.loaded = true
    screenerStoreState.totalPages = 1
    screenerStoreState.filters.page = 1
    screenerStoreState.filters.sortBy = 'factorScore'
    screenerStoreState.filters.order = 'desc'
    screenerStoreState.filters.minPe = ''
    screenerStoreState.filters.maxPe = ''
    screenerStoreState.filters.market = ''
    screenerStoreState.updateFilter.mockClear()
    screenerStoreState.setPage.mockClear()
  })

  it('renders screener results and links to detail', async () => {
    const wrapper = mount(ScreenerView, {
      global: { plugins: [createPinia()] }
    })
    await flushPromises()

    expect(fetchResultsMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('600519.SH')
    expect(wrapper.find('a[href="/stock/600519"]').exists()).toBe(true)
  })

  it('shows an empty state when real screener results are empty', async () => {
    screenerStoreState.results = []
    screenerStoreState.total = 0

    const wrapper = mount(ScreenerView, {
      global: { plugins: [createPinia()] }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('暂无符合条件的股票')
    expect(wrapper.text()).not.toContain('贵州茅台')
  })

  it('requests backend sorting when clicking a sortable header', async () => {
    const wrapper = mount(ScreenerView, {
      global: { plugins: [createPinia()] }
    })
    await flushPromises()
    fetchResultsMock.mockClear()

    const peHeader = wrapper.findAll('th').find((header) => header.text().includes('PE'))
    await peHeader.trigger('click')

    expect(screenerStoreState.updateFilter).toHaveBeenCalledWith('sortBy', 'pe')
    expect(screenerStoreState.updateFilter).toHaveBeenCalledWith('order', 'desc')
    expect(screenerStoreState.setPage).toHaveBeenCalledWith(1)
    expect(fetchResultsMock).toHaveBeenCalledTimes(1)
  })

  it('requests another page from the backend pagination controls', async () => {
    screenerStoreState.totalPages = 3
    screenerStoreState.filters.page = 2

    const wrapper = mount(ScreenerView, {
      global: { plugins: [createPinia()] }
    })
    await flushPromises()
    fetchResultsMock.mockClear()

    const nextButton = wrapper.findAll('button').find((button) => button.text().includes('下一页'))
    await nextButton.trigger('click')

    expect(screenerStoreState.setPage).toHaveBeenCalledWith(3)
    expect(fetchResultsMock).toHaveBeenCalledTimes(1)
  })
})
