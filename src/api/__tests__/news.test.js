import { beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from '../client.js'
import { fallbackFinancialNews, getFinancialNews } from '../news.js'

vi.mock('../client.js', () => ({
  default: {
    get: vi.fn()
  }
}))

describe('news api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('requests financial news from the backend', async () => {
    const pageResult = {
      records: [{ id: 11, title: '财经快讯', summary: '摘要' }],
      total: 1,
      page: 1,
      size: 3
    }
    apiClient.get.mockResolvedValue(pageResult)

    await expect(getFinancialNews({ page: 1, size: 3 })).resolves.toEqual(pageResult)
    expect(apiClient.get).toHaveBeenCalledWith('/news/financial', {
      params: { page: 1, size: 3 }
    })
  })

  it('returns fallback financial news when the backend is unavailable in dev', async () => {
    apiClient.get.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(getFinancialNews({ page: 1, size: 2 })).resolves.toEqual({
      records: fallbackFinancialNews.slice(0, 2),
      total: fallbackFinancialNews.length,
      page: 1,
      size: 2
    })
  })
})
