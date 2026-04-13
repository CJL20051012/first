import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import SearchResultsView from '../SearchResultsView.vue'

const pushMock = vi.fn()
const replaceMock = vi.fn()
let mockQuery = { q: '茅台' }

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: mockQuery }),
  useRouter: () => ({ push: pushMock, replace: replaceMock })
}))

vi.mock('../../api/stock.js', () => ({
  searchStocks: vi.fn()
}))

import { searchStocks } from '../../api/stock.js'

describe('SearchResultsView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    searchStocks.mockResolvedValue([{ name: '贵州茅台', code: '600519', change: 2.35 }])
  })

  it('renders search results', async () => {
    const wrapper = mount(SearchResultsView, {
      global: {
        plugins: [createPinia()]
      }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('600519.SH')
  })
})
