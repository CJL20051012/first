import { describe, expect, it, beforeEach, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import BentoGrid from '../BentoGrid.vue'
import Footer from '../Footer.vue'
import Hero from '../Hero.vue'
import MobileNav from '../MobileNav.vue'
import ResearchReports from '../ResearchReports.vue'
import Shortcuts from '../Shortcuts.vue'
import Sidebar from '../Sidebar.vue'
import { useUserStore } from '@/stores/user.js'

const routerMock = vi.hoisted(() => ({
  push: vi.fn(),
  route: { path: '/' }
}))

const notifyInfoMock = vi.hoisted(() => vi.fn())
const getResearchReportsMock = vi.hoisted(() => vi.fn())
const getHotSectorsMock = vi.hoisted(() => vi.fn())
const getAISignalsMock = vi.hoisted(() => vi.fn())
const getFinancialNewsMock = vi.hoisted(() => vi.fn())
const fallbackHotSectorsMock = vi.hoisted(() => [
  { sectorName: 'CPO 光模块', changePercent: 3.42, turnoverAmount: 145.2, leadingStock: '中际旭创', stockCount: 37 },
  { sectorName: '低空经济', changePercent: 2.15, turnoverAmount: 98.4, leadingStock: '万丰奥威', stockCount: 42 },
  { sectorName: '创新药', changePercent: -1.08, turnoverAmount: 212.8, leadingStock: '百济神州', stockCount: 56 },
  { sectorName: '存储芯片', changePercent: 1.84, turnoverAmount: 76.5, leadingStock: '兆易创新', stockCount: 28 },
  { sectorName: '高股息资产', changePercent: 0.12, turnoverAmount: 120.3, leadingStock: '中国神华', stockCount: 33 }
])
const fallbackFinancialNewsMock = vi.hoisted(() => [
  {
    id: 1,
    title: '证券交易印花税收入同比回落，市场关注交易活跃度变化',
    summary: '证券交易印花税收入同比回落，市场关注交易活跃度变化',
    source: '东方财富',
    publishTime: '2026-04-17 11:05:00'
  },
  {
    id: 2,
    title: '新一代消费电子供应链进入备货窗口，核心厂商受关注',
    summary: '新一代消费电子供应链进入备货窗口，核心厂商受关注',
    source: '东方财富',
    publishTime: '2026-04-17 10:48:00'
  },
  {
    id: 3,
    title: '现货黄金刷新阶段高点，避险资产波动加大',
    summary: '现货黄金刷新阶段高点，避险资产波动加大',
    source: '东方财富',
    publishTime: '2026-04-17 10:30:00'
  }
])

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: routerMock.push }),
  useRoute: () => routerMock.route
}))

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: notifyInfoMock,
  notifyError: vi.fn(),
  notifySuccess: vi.fn()
}))

vi.mock('@/api/research.js', () => ({
  getResearchReports: getResearchReportsMock
}))

vi.mock('@/api/market.js', () => ({
  getHotSectors: getHotSectorsMock,
  fallbackHotSectors: fallbackHotSectorsMock
}))

vi.mock('@/api/ai.js', () => ({
  getAISignals: getAISignalsMock
}))

vi.mock('@/api/news.js', () => ({
  getFinancialNews: getFinancialNewsMock,
  fallbackFinancialNews: fallbackFinancialNewsMock
}))

function mountWithMotion(component, options = {}) {
  const { pinia = createPinia(), ...mountOptions } = options
  setActivePinia(pinia)

  return mount(component, {
    ...mountOptions,
    global: {
      ...(mountOptions.global || {}),
      plugins: [pinia, ...(mountOptions.global?.plugins || [])],
      directives: {
        motion: {},
        ...(mountOptions.global?.directives || {})
      }
    }
  })
}

describe('home interactions', () => {
  beforeEach(() => {
    localStorage.clear()
    routerMock.push.mockClear()
    routerMock.route.path = '/'
    notifyInfoMock.mockClear()
    getResearchReportsMock.mockReset()
    getHotSectorsMock.mockReset()
    getAISignalsMock.mockReset()
    getFinancialNewsMock.mockReset()
    getHotSectorsMock.mockResolvedValue(fallbackHotSectorsMock)
    getAISignalsMock.mockResolvedValue([])
    getFinancialNewsMock.mockResolvedValue({
      records: fallbackFinancialNewsMock,
      total: fallbackFinancialNewsMock.length,
      page: 1,
      size: 3
    })
  })

  it('routes hero stock-code searches to detail pages', async () => {
    const wrapper = mountWithMotion(Hero)

    await wrapper.find('input').setValue('600519')
    await wrapper.find('form').trigger('submit')

    expect(routerMock.push).toHaveBeenCalledWith('/stock/600519')
  })

  it('routes hero keyword searches and notifies on empty input', async () => {
    const wrapper = mountWithMotion(Hero)

    await wrapper.find('form').trigger('submit')
    expect(notifyInfoMock).toHaveBeenCalledTimes(1)
    expect(routerMock.push).not.toHaveBeenCalled()

    await wrapper.find('input').setValue('白酒')
    await wrapper.find('form').trigger('submit')

    expect(routerMock.push).toHaveBeenCalledWith('/search?q=%E7%99%BD%E9%85%92')
  })

  it('exposes actionable shortcut links', () => {
    const wrapper = mountWithMotion(Shortcuts)
    const hrefs = wrapper.findAll('a').map((link) => link.attributes('href'))

    expect(hrefs).toEqual(['/screener', '/compare', '/reports', '/compare'])
  })

  it('turns the mobile nav into real route links', () => {
    routerMock.route.path = '/screener'
    const wrapper = mount(MobileNav)
    const hrefs = wrapper.findAll('a').map((link) => link.attributes('href'))

    expect(hrefs).toEqual(['/', '/screener', '/search', '/user'])
    expect(wrapper.text()).toContain('行情')
  })

  it('links bento intelligence and sector cards to existing pages', () => {
    const wrapper = mount(BentoGrid)
    const hrefs = wrapper.findAll('a').map((link) => link.attributes('href'))

    expect(hrefs).toContain('/stock/688012')
    expect(hrefs).toContain('/search?q=300760')
    expect(hrefs.some((href) => href?.startsWith('/search?q='))).toBe(true)
  })

  it('loads hot sectors without blocking fallback rendering', async () => {
    let resolveRequest
    getHotSectorsMock.mockImplementation(
      () =>
        new Promise((resolve) => {
          resolveRequest = resolve
        })
    )

    const wrapper = mountWithMotion(BentoGrid)

    expect(getHotSectorsMock).toHaveBeenCalledWith(5)
    expect(wrapper.text()).toContain('CPO 光模块')
    expect(wrapper.text()).toContain('更新中')

    resolveRequest([
      { sectorName: '算力租赁', changePercent: 2.66, turnoverAmount: 88.2, leadingStock: '中贝通信', stockCount: 48 },
      { sectorName: '机器人', changePercent: 1.95, turnoverAmount: 66.4, leadingStock: '汇川技术', stockCount: 31 }
    ])
    await flushPromises()

    expect(wrapper.text()).toContain('算力租赁')
    expect(wrapper.text()).toContain('+2.66%')
    expect(wrapper.text()).toContain('88.2 亿')
    expect(wrapper.text()).not.toContain('更新中')
    expect(wrapper.findAll('a').map((link) => link.attributes('href'))).toContain('/search?q=%E7%AE%97%E5%8A%9B%E7%A7%9F%E8%B5%81')
  })

  it('keeps default research reports for guests', async () => {
    const wrapper = mountWithMotion(ResearchReports)
    await flushPromises()

    expect(getResearchReportsMock).not.toHaveBeenCalled()
    expect(wrapper.findAll('img')).toHaveLength(2)
    expect(wrapper.findAll('a').map((link) => link.attributes('href'))).toContain('/reports')
  })

  it('renders real research snapshots for logged-in users', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    getResearchReportsMock.mockResolvedValue({
      records: [
        {
          id: 9,
          stockCode: '002594',
          stockName: 'BYD',
          year: 2024,
          summary: 'Electric vehicle and battery leadership summary',
          createTime: '2024-05-22T10:20:00'
        },
        {
          id: 10,
          stockCode: '688981',
          stockName: 'SMIC',
          year: 2024,
          summary: 'Foundry utilization recovery summary',
          createTime: '2024-05-21T09:00:00'
        }
      ],
      total: 2,
      page: 1,
      size: 2
    })

    const wrapper = mountWithMotion(ResearchReports, { pinia })
    await flushPromises()

    expect(getResearchReportsMock).toHaveBeenCalledWith({ page: 1, size: 2, sort: 'latest' })
    expect(wrapper.text()).toContain('BYD')
    expect(wrapper.text()).toContain('002594')
    expect(wrapper.text()).toContain('SMIC')
    expect(wrapper.text()).toContain('688981')
    expect(wrapper.text()).toContain('2024')
    expect(wrapper.text()).toContain('Electric vehicle and battery leadership summary')
    expect(wrapper.text()).toContain('顾南舟 · 汽车组')
    expect(wrapper.text()).toContain('季明川 · 半导体组')
    expect(wrapper.text()).toContain('2024/5/22')
    expect(wrapper.findAll('img')).toHaveLength(2)
    expect(wrapper.findAll('a').map((link) => link.attributes('href'))).toContain('/reports?id=9')
    expect(wrapper.findAll('a').map((link) => link.attributes('href'))).toContain('/reports?id=10')
  })

  it('falls back to default research reports when snapshot loading fails', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    getResearchReportsMock.mockRejectedValue(new Error('research unavailable'))

    const wrapper = mountWithMotion(ResearchReports, { pinia })
    await flushPromises()

    expect(getResearchReportsMock).toHaveBeenCalledWith({ page: 1, size: 2, sort: 'latest' })
    expect(wrapper.findAll('img')).toHaveLength(2)
  })

  it('routes sidebar entries and opens the membership dialog from the sidebar card', async () => {
    const wrapper = mountWithMotion(Sidebar)
    await flushPromises()
    const hrefs = wrapper.findAll('a').map((link) => link.attributes('href'))

    expect(hrefs).toContain('/stock/600519')
    expect(hrefs).toContain('/stock/300750')
    expect(hrefs).toContain('/stock/601138')
    expect(getFinancialNewsMock).toHaveBeenCalledWith({ page: 1, size: 3 })

    await wrapper.find('[aria-label="管理自选列表"]').trigger('click')
    expect(routerMock.push).toHaveBeenCalledWith('/user')

    await wrapper.findAll('button').find((button) => button.text().includes('立即申请会员')).trigger('click')
    expect(wrapper.find('.membership-dialog').exists()).toBe(true)
    expect(wrapper.text()).toContain('选择会员方案')

    await wrapper.find('.membership-dialog__backdrop').trigger('click')
    expect(wrapper.find('.membership-dialog').exists()).toBe(false)

    await wrapper.findAll('button').find((button) => button.text().includes('证券交易印花税收入同比回落')).trigger('click')
    expect(routerMock.push).toHaveBeenLastCalledWith(expect.stringContaining('/search?q='))
  })

  it('renders logged-in favorites in the sidebar when available', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.favoritesLoaded = true
    userStore.favorites = [
      { stockCode: '600519', stockName: 'Moutai', price: 1684.2, change: -0.85 },
      { stockCode: '300750', stockName: 'CATL', price: 192.45, change: 2.34 },
      { stockCode: '000001', stockName: 'Ping An Bank', price: null, change: null }
    ]
    const fetchFavoritesSpy = vi.spyOn(userStore, 'fetchFavorites')

    const wrapper = mountWithMotion(Sidebar, { pinia })
    await flushPromises()
    const hrefs = wrapper.findAll('a').map((link) => link.attributes('href'))

    expect(fetchFavoritesSpy).not.toHaveBeenCalled()
    expect(hrefs).toContain('/stock/600519')
    expect(hrefs).toContain('/stock/300750')
    expect(hrefs).toContain('/stock/000001')
    expect(wrapper.text()).toContain('600519.SH')
    expect(wrapper.text()).toContain('300750.SZ')
    expect(wrapper.text()).toContain('000001.SZ')
    expect(wrapper.text()).toContain('1,684.20')
    expect(wrapper.text()).toContain('-0.85%')
    expect(wrapper.text()).toContain('+2.34%')
    expect(wrapper.text()).toContain('--')
  })

  it('requests favorites for logged-in sidebar users when favorites are not loaded', async () => {
    const pinia = createPinia()
    setActivePinia(pinia)
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.favoritesLoaded = false
    const fetchFavoritesSpy = vi.spyOn(userStore, 'fetchFavorites').mockResolvedValue([])

    mountWithMotion(Sidebar, { pinia })
    await flushPromises()

    expect(fetchFavoritesSpy).toHaveBeenCalledTimes(1)
  })

  it('gives footer links explicit local feedback', async () => {
    const wrapper = mount(Footer)

    await wrapper.find('button').trigger('click')

    expect(notifyInfoMock).toHaveBeenCalledWith(expect.stringContaining('页面暂未开放'))
  })
})
