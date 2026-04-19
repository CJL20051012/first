import { beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from '../client.js'
import { importUserData } from '../user.js'

vi.mock('../client.js', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

describe('user api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('uploads multipart user data import requests', async () => {
    const file = new File(['stockCode,stockName\n600519,Maotai'], 'favorites.csv', {
      type: 'text/csv'
    })
    const response = { total: 1, success: 1, skipped: 0, errors: [] }
    apiClient.post.mockResolvedValue(response)

    await expect(importUserData(file)).resolves.toEqual(response)

    expect(apiClient.post).toHaveBeenCalledWith(
      '/user/import',
      expect.any(FormData),
      { headers: { 'Content-Type': 'multipart/form-data' } }
    )

    const formData = apiClient.post.mock.calls[0][1]
    expect(formData.get('file')).toBe(file)
    expect(formData.get('type')).toBe('favorites')
  })

  it('returns a dev fallback summary when import backend is unavailable', async () => {
    const file = new File(
      ['stockCode,stockName\n600519,Maotai\n000001,Pingan\nABC123,Invalid\n000001,Pingan Duplicate'],
      'favorites.csv',
      { type: 'text/csv' }
    )
    apiClient.post.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

    await expect(importUserData(file)).resolves.toMatchObject({
      total: 4,
      success: 2,
      skipped: 1,
      devFallback: true
    })

    const result = await importUserData(file)
    expect(result.errors).toHaveLength(1)
    expect(result.errors[0].stockCode).toBe('ABC123')
  })
})
