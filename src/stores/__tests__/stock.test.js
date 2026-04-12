import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useStockStore } from '../stock.js'

vi.mock('../../api/stock.js', () => ({
  getStockList: vi.fn(),
  getStockDetail: vi.fn(),
  getFinancialTrend: vi.fn()
}))

import { getFinancialTrend, getStockDetail, getStockList } from '../../api/stock.js'

describe('stock store', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    store = useStockStore()
  })

  it('loads hot stocks', async () => {
    getStockList.mockResolvedValue([{ name: '贵州茅台', code: '600519', change: 2.3 }])
    await store.fetchHotStocks()
    expect(store.hotStocks[0].name).toBe('贵州茅台')
  })

  it('stores detail and trend data', async () => {
    getStockDetail.mockResolvedValue({ name: '贵州茅台', code: '600519' })
    getFinancialTrend.mockResolvedValue([{ year: 2024, revenue: 1505, netProfit: 747 }])

    await store.fetchStockData('600519')

    expect(store.currentStock.code).toBe('600519')
    expect(store.financialTrend[0].year).toBe(2024)
  })
})