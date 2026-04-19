import { flushPromises, mount } from '@vue/test-utils'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import MarketStrip from '../MarketStrip.vue'

const getMarketIndicesMock = vi.hoisted(() => vi.fn())
const fallbackMarketIndicesMock = vi.hoisted(() => [
  { code: '000001', name: '上证指数', point: 3047.12, changePercent: -0.21 },
  { code: '399001', name: '深证成指', point: 9394.61, changePercent: 0.45 },
  { code: '399006', name: '创业板指', point: 1807.05, changePercent: 0.82 },
  { code: '000688', name: '科创50', point: 754.2, changePercent: -0.12 },
  { code: 'HSI', name: '恒生指数', point: 16723.92, changePercent: 1.18 }
])

vi.mock('@/api/market.js', () => ({
  fallbackMarketIndices: fallbackMarketIndicesMock,
  getMarketIndices: getMarketIndicesMock
}))

describe('MarketStrip', () => {
  beforeEach(() => {
    getMarketIndicesMock.mockReset()
  })

  it('renders backend market index data when available', async () => {
    getMarketIndicesMock.mockResolvedValue([
      { code: '000001', name: '上证指数', point: 3200.12, changePercent: 1.23 },
      { code: 'HSI', name: '恒生指数', point: null, changePercent: null }
    ])

    const wrapper = mount(MarketStrip)
    await flushPromises()

    expect(getMarketIndicesMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('上证指数 SHANGHAI')
    expect(wrapper.text()).toContain('3,200.12')
    expect(wrapper.text()).toContain('+1.23%')
    expect(wrapper.text()).toContain('恒生指数 HANG SENG')
    expect(wrapper.text()).toContain('--')
  })

  it('keeps fallback market data when loading fails', async () => {
    getMarketIndicesMock.mockRejectedValue(new Error('market unavailable'))

    const wrapper = mount(MarketStrip)
    await flushPromises()

    expect(wrapper.text()).toContain('上证指数 SHANGHAI')
    expect(wrapper.text()).toContain('3,047.12')
    expect(wrapper.text()).toContain('-0.21%')
  })
})
