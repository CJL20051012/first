import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useSearchStore } from '../search.js'

vi.mock('@/api/stock.js', () => ({
  searchStocks: vi.fn()
}))

import { searchStocks } from '@/api/stock.js'

describe('search store', () => {
  let store

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    store = useSearchStore()
  })

  it('loads paged stock search results with filters', async () => {
    searchStocks.mockResolvedValue({
      records: [{ code: '600519', name: 'Moutai' }],
      total: 7,
      page: 2,
      size: 5
    })

    const results = await store.search({
      keyword: '  600519  ',
      industry: 'Baijiu',
      market: 'A股',
      page: 2,
      size: 5
    })

    expect(searchStocks).toHaveBeenCalledWith({
      keyword: '600519',
      industry: 'Baijiu',
      market: 'A股',
      page: 2,
      size: 5
    })
    expect(results).toEqual([{ code: '600519', name: 'Moutai' }])
    expect(store.total).toBe(7)
    expect(store.page).toBe(2)
    expect(store.size).toBe(5)
    expect(store.settledKeyword).toBe('600519')
  })

  it('keeps compatibility with legacy array search responses', async () => {
    searchStocks.mockResolvedValue([{ code: '000858', name: 'Wuliangye' }])

    await store.search('000858')

    expect(searchStocks).toHaveBeenCalledWith({
      keyword: '000858',
      industry: undefined,
      market: undefined,
      page: 1,
      size: 20
    })
    expect(store.results).toEqual([{ code: '000858', name: 'Wuliangye' }])
    expect(store.total).toBe(1)
  })
})
