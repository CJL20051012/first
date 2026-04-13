import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { reactive } from 'vue'
import UserCenterView from '../UserCenterView.vue'

const pushMock = vi.fn()
const refreshUserDataMock = vi.fn(() => Promise.resolve())
const removeFavoriteMock = vi.fn(() => Promise.resolve())
const logoutMock = vi.fn()
const saveResearchNoteMock = vi.fn(() => Promise.resolve())
const fetchFavoritesMock = vi.fn(() => Promise.resolve())
const fetchHistoryMock = vi.fn(() => Promise.resolve())
const notifyInfoMock = vi.fn()
const fetchReportsMock = vi.fn(() => Promise.resolve())
const fetchStatusMock = vi.fn(() => Promise.resolve())

const userStoreState = reactive({
  userInfo: { name: 'Alice', registerDate: '2024-01-15' },
  isLoggedIn: true,
  favorites: [],
  history: [],
  favoritesLoading: false,
  historyLoading: false,
  favoritesPagination: { total: 1, page: 1, size: 20 },
  historyPagination: { total: 1, page: 1, size: 20 },
  favoriteCount: 1,
  historyCount: 1,
  userDataError: '',
  refreshUserData: refreshUserDataMock,
  removeFavorite: removeFavoriteMock,
  logout: logoutMock,
  saveResearchNote: saveResearchNoteMock,
  fetchFavorites: fetchFavoritesMock,
  fetchHistory: fetchHistoryMock
})

const reportStoreState = reactive({
  reports: [],
  reportsLoading: false,
  reportsError: '',
  pagination: { total: 1, page: 1, size: 10 },
  fetchReports: fetchReportsMock,
  exportMarkdown: vi.fn()
})

const systemStoreState = reactive({
  snapshot: {
    dataSource: 'akshare',
    stockCount: 200,
    financialReportCount: 500,
    quoteSnapshotCount: 300
  },
  loading: false,
  tasks: [{ state: 'SUCCESS' }],
  fetchStatus: fetchStatusMock
})

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

vi.mock('@/stores/user.js', () => ({
  useUserStore: () => userStoreState
}))

vi.mock('@/stores/research-report.js', () => ({
  useResearchReportStore: () => reportStoreState
}))

vi.mock('@/stores/system-status.js', () => ({
  useSystemStatusStore: () => systemStoreState
}))

vi.mock('@/utils/notify.js', () => ({
  notifyError: vi.fn(),
  notifySuccess: vi.fn(),
  notifyInfo: (...args) => notifyInfoMock(...args)
}))

describe('UserCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    userStoreState.favorites = [
      {
        code: '600519',
        name: '贵州茅台',
        time: '2024-03-01',
        tags: '高 ROE',
        note: '继续跟踪',
        researchStatus: 'watching'
      }
    ]
    userStoreState.history = [
      { code: '300750', name: '宁德时代', time: '2024-03-02', keyword: '新能源' }
    ]
    reportStoreState.reports = [
      {
        id: 1,
        stockCode: '600519',
        stockName: '贵州茅台',
        year: 2024,
        summary: '报告摘要',
        reportMarkdown: '# 报告'
      }
    ]
  })

  it('renders profile, favorites, history, and reports', () => {
    const wrapper = mount(UserCenterView)
    expect(wrapper.text()).toContain('Alice')
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('宁德时代')
    expect(wrapper.text()).toContain('报告摘要')
  })

  it('supports switching account and logging out', async () => {
    const wrapper = mount(UserCenterView)

    await wrapper.find('.switch-account-btn').trigger('click')
    expect(logoutMock).toHaveBeenCalledTimes(1)
    expect(pushMock).toHaveBeenCalledWith('/login')
    expect(notifyInfoMock).toHaveBeenCalledWith('已退出当前账号，请登录其他账户')

    await wrapper.find('.logout-btn').trigger('click')
    expect(logoutMock).toHaveBeenCalledTimes(2)
    expect(pushMock).toHaveBeenCalledWith('/')
    expect(notifyInfoMock).toHaveBeenCalledWith('已退出登录')
  })
})
