import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useUserStore } from '@/stores/user.js'
import SearchResultsView from '../SearchResultsView.vue'

vi.mock('@/api/stock.js', () => ({
  searchStocks: vi.fn()
}))

vi.mock('@/api/research.js', () => ({
  getResearchReports: vi.fn()
}))

vi.mock('@/api/search.js', () => ({
  getSearchViewpoints: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: { q: '茅台' } })
}))

import { searchStocks } from '@/api/stock.js'
import { getResearchReports } from '@/api/research.js'
import { getSearchViewpoints } from '@/api/search.js'

function createRouterLinkStub() {
  return {
    props: ['to'],
    template: '<a :data-to="to"><slot /></a>'
  }
}

function mountView(options = {}) {
  const { loggedIn = false } = options
  const pinia = createPinia()
  setActivePinia(pinia)

  const userStore = useUserStore()
  userStore.isLoggedIn = loggedIn
  userStore.userInfo = loggedIn ? { name: 'Alice', role: 'USER' } : null

  return mount(SearchResultsView, {
    global: {
      plugins: [pinia],
      stubs: {
        RouterLink: createRouterLinkStub(),
        MiniSparkline: true
      }
    }
  })
}

describe('SearchResultsView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()

    searchStocks.mockResolvedValue({
      records: [{ name: '贵州茅台', code: '600519', industry: '白酒', change: 2.35, price: 1684.2 }],
      total: 1,
      page: 1,
      size: 4
    })

    getSearchViewpoints.mockResolvedValue({
      records: [
        {
          id: 'vp-1',
          title: '贵州茅台观点',
          summary: '白酒龙头景气度维持高位。',
          tag: 'Fundamental',
          source: 'Stock Search',
          stockCode: '600519',
          to: '/stock/600519',
          publishedAt: '2026-04-18T10:00:00'
        }
      ],
      total: 1,
      page: 1,
      size: 4
    })

    getResearchReports.mockResolvedValue({
      records: [
        {
          id: 1,
          stockCode: '600519',
          stockName: '贵州茅台',
          year: 2024,
          summary: '白酒龙头经营韧性延续。',
          createTime: '2026-04-17T10:00:00'
        }
      ],
      total: 1,
      page: 1,
      size: 5
    })
  })

  it('loads stock and viewpoint results while skipping reports for logged-out users', async () => {
    const wrapper = mountView()
    await flushPromises()

    expect(searchStocks).toHaveBeenCalledWith(
      expect.objectContaining({
        keyword: '茅台',
        market: 'a-share',
        page: 1,
        size: 4
      })
    )
    expect(getSearchViewpoints).toHaveBeenCalledWith({
      keyword: '茅台',
      industry: undefined,
      market: 'a-share',
      recentDays: 30,
      page: 1,
      size: 4
    })
    expect(getResearchReports).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('登录后可搜索研报')
  })

  it('loads report results for logged-in users and links directly to report detail', async () => {
    const wrapper = mountView({ loggedIn: true })
    await flushPromises()

    expect(getResearchReports).toHaveBeenCalledWith({
      keyword: '茅台',
      page: 1,
      size: 5,
      recentDays: 30
    })
    expect(wrapper.text()).toContain('研报 (1)')
    expect(wrapper.text()).toContain('贵州茅台（600519）2024 年研究报告')
    expect(wrapper.find('[data-to="/reports?id=1"]').exists()).toBe(true)
  })

  it('loads more viewpoints with backend paging', async () => {
    getSearchViewpoints
      .mockResolvedValueOnce({
        records: [
          {
            id: 'vp-1',
            title: '贵州茅台观点',
            summary: '白酒龙头景气度维持高位。',
            tag: 'Fundamental',
            source: 'Stock Search',
            stockCode: '600519',
            to: '/stock/600519',
            publishedAt: '2026-04-18T10:00:00'
          }
        ],
        total: 2,
        page: 1,
        size: 4
      })
      .mockResolvedValueOnce({
        records: [
          {
            id: 'vp-2',
            title: '茅台渠道观察',
            summary: '库存和批价跟踪继续改善。',
            tag: 'News',
            source: 'Local Fallback',
            stockCode: '600519',
            to: '/stock/600519',
            publishedAt: '2026-04-18T11:00:00'
          }
        ],
        total: 2,
        page: 2,
        size: 4
      })

    const wrapper = mountView()
    await flushPromises()

    const loadMoreButton = wrapper.findAll('button').find((button) => button.text() === '加载更多观点')
    await loadMoreButton.trigger('click')
    await flushPromises()

    expect(getSearchViewpoints).toHaveBeenLastCalledWith({
      keyword: '茅台',
      industry: undefined,
      market: 'a-share',
      recentDays: 30,
      page: 2,
      size: 4
    })
    expect(wrapper.text()).toContain('茅台渠道观察')
  })
})
