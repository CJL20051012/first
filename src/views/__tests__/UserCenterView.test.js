import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { reactive } from 'vue'
import UserCenterView from '../UserCenterView.vue'

const refreshUserDataMock = vi.fn(() => Promise.resolve())
const fetchFavoritesMock = vi.fn(() => Promise.resolve())
const removeFavoriteMock = vi.fn(() => Promise.resolve())
const getResearchDraftsMock = vi.fn(() => Promise.resolve({ records: [], total: 0, page: 1, size: 20 }))
const getResearchReportsMock = vi.fn(() => Promise.resolve({ records: [], total: 0, page: 1, size: 20 }))
const createResearchDraftMock = vi.fn(() => Promise.resolve({ id: 1, title: '新建研究草稿 2026/4/19' }))
const getResearchDraftMock = vi.fn(() => Promise.resolve({ id: 1, title: '测试草稿', stockCode: '600519', content: '正文', source: 'manual' }))
const updateResearchDraftMock = vi.fn(() => Promise.resolve())
const deleteResearchDraftMock = vi.fn(() => Promise.resolve())
const importUserDataMock = vi.fn(() =>
  Promise.resolve({
    total: 2,
    success: 1,
    skipped: 1,
    errors: [{ line: 4, stockCode: 'ABC123', message: '股票代码必须为 6 位数字' }]
  })
)
const notifySuccessMock = vi.fn()
const notifyErrorMock = vi.fn()
const routeState = reactive({ query: {} })
const routerReplaceMock = vi.fn(() => Promise.resolve())

const userStoreState = reactive({
  isLoggedIn: true,
  userInfo: { name: 'Alice' },
  favorites: [],
  history: [],
  favoritesLoading: false,
  historyLoading: false,
  userDataError: '',
  favoritesPagination: { total: 2, page: 1, size: 20 },
  historyPagination: { total: 1, page: 1, size: 20 },
  refreshUserData: refreshUserDataMock,
  fetchFavorites: fetchFavoritesMock,
  removeFavorite: removeFavoriteMock,
  get favoriteCount() {
    return this.favoritesPagination.total
  }
})

vi.mock('@/stores/user.js', () => ({
  useUserStore: () => userStoreState
}))

vi.mock('@/api/research.js', () => ({
  getResearchDrafts: (...args) => getResearchDraftsMock(...args),
  getResearchReports: (...args) => getResearchReportsMock(...args),
  createResearchDraft: (...args) => createResearchDraftMock(...args),
  getResearchDraft: (...args) => getResearchDraftMock(...args),
  updateResearchDraft: (...args) => updateResearchDraftMock(...args),
  deleteResearchDraft: (...args) => deleteResearchDraftMock(...args)
}))

vi.mock('@/api/user.js', () => ({
  importUserData: (...args) => importUserDataMock(...args)
}))

vi.mock('@/utils/notify.js', () => ({
  notifySuccess: (...args) => notifySuccessMock(...args),
  notifyError: (...args) => notifyErrorMock(...args)
}))

vi.mock('vue-router', () => ({
  useRoute: () => routeState,
  useRouter: () => ({
    replace: routerReplaceMock,
    push: vi.fn(() => Promise.resolve())
  })
}))

describe('UserCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routeState.query = {}
    getResearchDraftsMock.mockResolvedValue({ records: [], total: 0, page: 1, size: 20 })
    getResearchReportsMock.mockResolvedValue({ records: [], total: 0, page: 1, size: 20 })
    createResearchDraftMock.mockResolvedValue({ id: 1, title: '新建研究草稿 2026/4/19' })
    importUserDataMock.mockResolvedValue({
      total: 2,
      success: 1,
      skipped: 1,
      errors: [{ line: 4, stockCode: 'ABC123', message: '股票代码必须为 6 位数字' }]
    })
    userStoreState.isLoggedIn = true
    userStoreState.userInfo = { name: 'Alice' }
    userStoreState.favorites = [
      { code: '600519', name: '贵州茅台', industry: '白酒', price: '1684.00', change: 2.45 },
      { code: '300750', name: '宁德时代', industry: '锂电池', price: '192.45', change: -1.12 }
    ]
    userStoreState.history = [{ code: '600519', name: '贵州茅台', time: '刚刚' }]
    userStoreState.favoritesLoading = false
    userStoreState.historyLoading = false
    userStoreState.userDataError = ''
    userStoreState.favoritesPagination = { total: 2, page: 1, size: 20 }
  })

  function mountView() {
    return mount(UserCenterView, {
      global: {
        plugins: [createPinia()],
        stubs: {
          RouterLink: {
            props: ['to'],
            template: '<a :data-to="to"><slot /></a>'
          },
          WorkspaceSidebar: true,
          Transition: false
        }
      }
    })
  }

  it('loads synced drafts and reports on mount', async () => {
    getResearchDraftsMock.mockResolvedValue({
      records: [
        {
          id: 8,
          title: '白酒渠道反馈跟踪纪要',
          stockCode: '600519',
          content: '草稿内容',
          source: 'manual',
          status: 'draft',
          createTime: '2026-04-18T08:00:00',
          updateTime: '2026-04-18T09:30:00'
        }
      ],
      total: 1,
      page: 1,
      size: 20
    })
    getResearchReportsMock.mockResolvedValue({
      records: [
        {
          id: 18,
          stockCode: '300750',
          stockName: '宁德时代',
          year: 2024,
          summary: '已完成报告摘要',
          createTime: '2026-04-18T10:20:00',
          updateTime: '2026-04-18T10:20:00'
        }
      ],
      total: 1,
      page: 1,
      size: 20
    })

    const wrapper = mountView()
    await flushPromises()

    expect(refreshUserDataMock).toHaveBeenCalledTimes(1)
    expect(getResearchDraftsMock).toHaveBeenCalledWith({ page: 1, size: 20 })
    expect(getResearchReportsMock).toHaveBeenCalledWith({ page: 1, size: 20, sort: 'latest' })
    expect(wrapper.text()).toContain('欢迎回来，Alice')
    expect(wrapper.text()).toContain('我的自选')
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('宁德时代 2024 年研究报告')
  })

  it('imports csv data and shows the import summary', async () => {
    const wrapper = mountView()
    await flushPromises()

    const input = wrapper.get('input[type="file"]')
    const file = new File(['stockCode,stockName\n600519,Maotai'], 'favorites.csv', {
      type: 'text/csv'
    })
    Object.defineProperty(input.element, 'files', {
      value: [file]
    })

    await input.trigger('change')
    await flushPromises()

    expect(importUserDataMock).toHaveBeenCalledWith(file, 'favorites')
    expect(refreshUserDataMock).toHaveBeenCalledTimes(2)
    expect(notifySuccessMock).toHaveBeenCalledWith('导入完成')
    expect(wrapper.text()).toContain('导入完成')
    expect(wrapper.text()).toContain('成功 1 条')
    expect(wrapper.text()).toContain('跳过 1 条')
    expect(wrapper.text()).toContain('失败 1 条')
  })

  it('creates a draft from the user center and opens the editor', async () => {
    const wrapper = mountView()
    await flushPromises()

    const createButton = wrapper.findAll('button').find((button) => button.text() === '新建草稿')
    await createButton.trigger('click')
    await flushPromises()

    expect(createResearchDraftMock).toHaveBeenCalledWith({
      title: expect.stringMatching(/^新建研究草稿 /),
      stockCode: '',
      content: '',
      source: 'manual'
    })
    expect(wrapper.text()).toContain('编辑草稿')
    expect(notifySuccessMock).toHaveBeenCalledWith('草稿已创建')
  })

  it('removes a favorite directly from the watchlist panel', async () => {
    const wrapper = mountView()
    await flushPromises()

    const removeButton = wrapper.findAll('button').find((button) => button.text() === '移除')
    await removeButton.trigger('click')
    await flushPromises()

    expect(removeFavoriteMock).toHaveBeenCalledWith('600519')
    expect(notifySuccessMock).toHaveBeenCalledWith('已从自选列表移除')
  })

  it('opens the flexible favorites dialog from the watchlist panel', async () => {
    const wrapper = mountView()
    await flushPromises()

    const openButton = wrapper.findAll('button').find((button) => button.text() === '查看全部')
    await openButton.trigger('click')

    expect(wrapper.text()).toContain('我的自选全览')
    expect(wrapper.text()).toContain('这里保留可弹性展开的管理窗口')
  })

  it('opens a synced compare draft when the route contains draftId', async () => {
    routeState.query = { draftId: '1', work: 'draft' }

    const wrapper = mountView()
    await flushPromises()
    await flushPromises()

    expect(getResearchDraftMock).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('编辑草稿')
    expect(routerReplaceMock).toHaveBeenCalled()
  })
})
