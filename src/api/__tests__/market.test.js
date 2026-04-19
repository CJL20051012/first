import { beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from '../client.js'
import {
  fallbackHotSectors,
  fallbackMarketIndices,
  getHotSectors,
  getMarketIndices
} from '../market.js'

vi.mock('../client.js', () => ({
  default: {
    get: vi.fn()
  }
}))

describe('market api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('requests market indices from the backend', async () => {
    const records = [{ code: '000001', name: '上证指数', point: 3150, changePercent: 0.5 }]
    apiClient.get.mockResolvedValue(records)

    await expect(getMarketIndices()).resolves.toEqual(records)
    expect(apiClient.get).toHaveBeenCalledWith('/market/indices')
  })

  it('returns fallback indices when the backend is unavailable in dev', async () => {
    apiClient.get.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(getMarketIndices()).resolves.toEqual(fallbackMarketIndices)
  })

  it('requests hot sectors from the backend with a limit', async () => {
    const records = [{ sectorName: '算力租赁', changePercent: 2.66, turnoverAmount: 88.2 }]
    apiClient.get.mockResolvedValue(records)

    await expect(getHotSectors(3)).resolves.toEqual(records)
    expect(apiClient.get).toHaveBeenCalledWith('/market/sectors/hot', {
      params: { limit: 3 }
    })
  })

  it('returns fallback hot sectors when the backend is unavailable in dev', async () => {
    apiClient.get.mockRejectedValue(Object.assign(new Error('ECONNREFUSED'), { code: 'ECONNREFUSED' }))

    await expect(getHotSectors(2)).resolves.toEqual(fallbackHotSectors.slice(0, 2))
  })
})
