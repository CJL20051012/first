import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useCompareStore } from '../compare.js'

vi.mock('../../api/stock.js', () => ({
  getStockList: vi.fn()
}))

vi.mock('../../api/compare.js', () => ({
  getCompareData: vi.fn(),
  getRadarData: vi.fn(),
  getAICompareAnalysis: vi.fn()
}))

import { getStockList } from '../../api/stock.js'
import { getAICompareAnalysis, getCompareData, getRadarData } from '../../api/compare.js'

describe('compare store', () => {
  let store

  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    store = useCompareStore()
    getStockList.mockResolvedValue([
      { name: '贵州茅台', code: '600519' },
      { name: '五粮液', code: '000858' }
    ])
  })

  it('loads compare and AI data', async () => {
    getCompareData.mockResolvedValue({
      companyAData: { revenue: 1505 },
      companyBData: { revenue: 832 }
    })
    getRadarData.mockResolvedValue({ dimensions: ['盈利能力'], companyA: [95], companyB: [78] })
    getAICompareAnalysis.mockResolvedValue({ content: 'AI 对比摘要' })

    await store.fetchOptions()
    await store.fetchCompareData()

    expect(store.companyAData.revenue).toBe(1505)
    expect(store.aiContent).toBe('AI 对比摘要')
  })

  it('keeps a preselected stock while fetching real options', async () => {
    store.setCompanyA({ name: '贵州茅台', code: '600519' })

    await store.fetchOptions()

    expect(store.stockOptions).toEqual([
      { name: '贵州茅台', code: '600519' },
      { name: '五粮液', code: '000858' }
    ])
    expect(store.companyA.code).toBe('600519')
    expect(store.companyB.code).toBe('000858')
  })
})
