import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useScreenerStore } from '../screener.js'

vi.mock('@/api/stock.js', () => ({
  screenStocks: vi.fn()
}))

import { screenStocks } from '@/api/stock.js'

describe('screener store', () => {
  let store

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    store = useScreenerStore()
  })

  it('loads paged screener results with trimmed filters', async () => {
    screenStocks.mockResolvedValue({
      records: [{ code: '600519', name: '贵州茅台' }],
      total: 13,
      page: 2,
      size: 12
    })

    store.updateFilter('keyword', '  茅台  ')
    store.updateFilter('industry', '')
    store.updateFilter('minRoe', '0.3')
    store.updateFilter('minPe', '10')
    store.updateFilter('maxPe', '30')
    store.updateFilter('market', '主板')
    store.setPage(2)

    await store.fetchResults()

    expect(screenStocks).toHaveBeenCalledWith({
      keyword: '茅台',
      industry: undefined,
      minRoe: '0.3',
      maxDebtRatio: undefined,
      minYoyRevenue: undefined,
      minYoyNetProfit: undefined,
      minFactorScore: undefined,
      minPe: '10',
      maxPe: '30',
      market: '主板',
      sortBy: 'factorScore',
      order: 'desc',
      page: 2,
      size: 12
    })
    expect(store.results[0].code).toBe('600519')
    expect(store.totalPages).toBe(2)
    expect(store.loaded).toBe(true)
  })

  it('keeps loading, error, and empty states mutually understandable', async () => {
    screenStocks.mockRejectedValue(new Error('network down'))

    await expect(store.fetchResults()).rejects.toThrow('network down')

    expect(store.loading).toBe(false)
    expect(store.results).toEqual([])
    expect(store.total).toBe(0)
    expect(store.error).toBe('network down')
  })
})
