import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import HomeView from '../HomeView.vue'

vi.mock('@/api/stock.js', () => ({
  getStockList: vi.fn()
}))

vi.mock('@/api/news.js', () => ({
  getFinancialNews: vi.fn(),
  fallbackFinancialNews: [
    {
      id: 1,
      title: '财经快讯A',
      summary: '财经快讯A摘要',
      source: '东方财富',
      publishTime: '2026-04-17 11:05:00'
    }
  ]
}))

const pushMock = vi.fn()
vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

import { getStockList } from '@/api/stock.js'
import { getFinancialNews } from '@/api/news.js'

describe('HomeView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getStockList.mockResolvedValue([
      { name: '贵州茅台', code: '600519', change: 2.35, price: 1684.2 },
      { name: '宁德时代', code: '300750', change: -1.28, price: 192.45 },
      { name: '中国平安', code: '601318', change: 0.85, price: 45.62 }
    ])
    getFinancialNews.mockResolvedValue({
      records: [
        {
          id: 5,
          title: '财经快讯B',
          summary: '财经快讯B摘要',
          source: '东方财富',
          publishTime: '2026-04-17 10:48:00'
        }
      ],
      total: 1,
      page: 1,
      size: 3
    })
  })

  it('loads market dashboard content, hot stocks, and financial news on mount', async () => {
    const wrapper = mount(HomeView, {
      global: {
        plugins: [createPinia()]
      }
    })
    await flushPromises()

    expect(getStockList).toHaveBeenCalledTimes(1)
    expect(getFinancialNews).toHaveBeenCalledWith({ page: 1, size: 3 })
    expect(wrapper.text()).toContain('财经快讯B摘要')
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('研报中心')
  })
})
