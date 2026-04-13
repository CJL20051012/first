import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import ScreenerView from '../ScreenerView.vue'

const pushMock = vi.fn(() => Promise.resolve())
const fetchResultsMock = vi.fn(() => Promise.resolve())
const fetchFavoritesMock = vi.fn(() => Promise.resolve())
const addFavoriteMock = vi.fn(() => Promise.resolve())
const notifyInfoMock = vi.fn()
const notifySuccessMock = vi.fn()

const screenerStoreState = reactive({
  filters: {
    keyword: '',
    industry: '',
    minRoe: '',
    maxDebtRatio: '',
    minYoyRevenue: '',
    minYoyNetProfit: '',
    minFactorScore: '',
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
  updateFilter: vi.fn((key, value) => {
    screenerStoreState.filters[key] = value
  }),
  setPage: vi.fn((page) => {
    screenerStoreState.filters.page = page
  }),
  resetFilters: vi.fn()
})

const userStoreState = reactive({
  isLoggedIn: false,
  favorites: [],
  fetchFavorites: fetchFavoritesMock,
  addFavorite: addFavoriteMock
})

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

vi.mock('@/stores/screener.js', () => ({
  useScreenerStore: () => screenerStoreState
}))

vi.mock('@/stores/user.js', () => ({
  useUserStore: () => userStoreState
}))

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: (...args) => notifyInfoMock(...args),
  notifySuccess: (...args) => notifySuccessMock(...args)
}))

describe('ScreenerView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    Object.assign(screenerStoreState.filters, {
      keyword: '',
      industry: '',
      minRoe: '',
      maxDebtRatio: '',
      minYoyRevenue: '',
      minYoyNetProfit: '',
      minFactorScore: '',
      sortBy: 'factorScore',
      order: 'desc',
      page: 1,
      size: 12
    })
    screenerStoreState.results = [
      {
        code: '600519',
        name: '贵州茅台',
        industry: '白酒',
        roe: 0.318,
        debtRatio: 0.224,
        yoyRevenue: 0.101,
        yoyNetProfit: 0.087,
        factorScore: 82.5,
        profitabilityScore: 90,
        growthScore: 72,
        solvencyScore: 86,
        cashflowScore: 80,
        factorSummary: '综合因子较强',
        missingFields: []
      }
    ]
    screenerStoreState.total = 1
    screenerStoreState.loaded = true
    screenerStoreState.error = ''
    userStoreState.isLoggedIn = false
    userStoreState.favorites = []
  })

  it('renders screener results and navigates to detail', async () => {
    const wrapper = mount(ScreenerView)
    await flushPromises()

    expect(fetchResultsMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('600519.SH')

    const detailButton = wrapper.findAll('button').find((button) => button.text() === '查看详情')
    await detailButton.trigger('click')

    expect(pushMock).toHaveBeenCalledWith('/stock/600519')
  })

  it('redirects unauthenticated users when adding to observation pool', async () => {
    const wrapper = mount(ScreenerView)
    await flushPromises()

    const favoriteButton = wrapper.findAll('button').find((button) => button.text() === '加入观察池')
    await favoriteButton.trigger('click')

    expect(notifyInfoMock).toHaveBeenCalledWith('请先登录后再加入观察池')
    expect(pushMock).toHaveBeenCalledWith('/login')
    expect(addFavoriteMock).not.toHaveBeenCalled()
  })
})
