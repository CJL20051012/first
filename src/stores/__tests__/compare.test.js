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

  it('loads compare data and retains AI provider metadata', async () => {
    getCompareData.mockResolvedValue({
      companyAData: { revenue: 1505, roe: 0.35, yoyRevenue: 0.18 },
      companyBData: { revenue: 832, roe: 0.23, yoyRevenue: 0.12 }
    })
    getRadarData.mockResolvedValue({ dimensions: ['盈利能力'], companyA: [95], companyB: [78] })
    getAICompareAnalysis.mockResolvedValue({
      content: '谁更强：贵州茅台。为什么：ROE 更高。适合什么场景：适合稳健持有。',
      provider: 'template',
      source: 'template-fallback',
      fallback: true,
      generatedAt: '2026-04-19T03:31:20'
    })

    await store.fetchOptions()
    await store.fetchCompareData()

    expect(store.companyAData.revenue).toBe(1505)
    expect(store.aiContent).toContain('谁更强')
    expect(store.aiMeta.fallback).toBe(true)
    expect(store.aiSections.winner).toContain('贵州茅台')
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
