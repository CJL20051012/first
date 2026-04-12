import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import CompareView from '../CompareView.vue'

vi.mock('../../api/stock.js', () => ({
  getStockList: vi.fn()
}))

vi.mock('../../api/compare.js', () => ({
  getCompareData: vi.fn(),
  getRadarData: vi.fn(),
  getAICompareAnalysis: vi.fn()
}))

vi.mock('../../components/ChartWrapper.vue', () => ({
  default: {
    template: '<div class="chart-stub"></div>'
  }
}))

import { getStockList } from '../../api/stock.js'
import { getAICompareAnalysis, getCompareData, getRadarData } from '../../api/compare.js'

describe('CompareView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getStockList.mockResolvedValue([
      { name: '贵州茅台', code: '600519' },
      { name: '五粮液', code: '000858' }
    ])
    getCompareData.mockResolvedValue({
      companyAData: { revenue: 1505 },
      companyBData: { revenue: 832 }
    })
    getRadarData.mockResolvedValue({ dimensions: ['盈利能力'], companyA: [95], companyB: [78] })
    getAICompareAnalysis.mockResolvedValue({ content: 'AI 对比摘要' })
  })

  it('renders compare data and AI summary', async () => {
    const wrapper = mount(CompareView, {
      global: {
        plugins: [createPinia()]
      }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('AI 对比摘要')
    expect(wrapper.find('.chart-stub').exists()).toBe(true)
  })
})
