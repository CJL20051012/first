import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import HomeView from '../HomeView.vue'

vi.mock('../../api/stock.js', () => ({
  getStockList: vi.fn()
}))

const pushMock = vi.fn()
vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

import { getStockList } from '../../api/stock.js'

describe('HomeView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getStockList.mockResolvedValue([
      { name: '贵州茅台', code: '600519', change: 2.35 },
      { name: '五粮液', code: '000858', change: -1.28 },
      { name: '中国平安', code: '601318', change: 0.85 },
      { name: '招商银行', code: '600036', change: 1.52 }
    ])
  })

  it('loads hot stocks on mount', async () => {
    const wrapper = mount(HomeView, {
      global: {
        plugins: [createPinia()],
        stubs: {
          StockCard: {
            props: ['name', 'code', 'change'],
            template: '<button class="stock-card-stub">{{ name }}</button>'
          }
        }
      }
    })
    await flushPromises()

    expect(wrapper.findAll('.stock-card-stub')).toHaveLength(4)
  })
})