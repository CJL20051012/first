import { describe, expect, it, vi } from 'vitest'
import { useStockData } from '../useStockData.js'

vi.mock('../../api/stock.js', () => ({
  getStockDetail: vi.fn(),
  getFinancialData: vi.fn()
}))

import { getFinancialData, getStockDetail } from '../../api/stock.js'

describe('useStockData', () => {
  it('stores detail and financial data on success', async () => {
    getStockDetail.mockResolvedValue({ name: '贵州茅台', code: '600519' })
    getFinancialData.mockResolvedValue({ year: 2024, revenue: 1505 })

    const { stockInfo, financialData, fetchData } = useStockData()
    await fetchData('600519', 2024)

    expect(stockInfo.value.name).toBe('贵州茅台')
    expect(financialData.value.year).toBe(2024)
  })
})