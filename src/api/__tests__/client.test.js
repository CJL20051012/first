import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { clearStoredToken, setStoredToken } from '../../utils/auth-session.js'

vi.mock('../../services/auth-handler.js', () => ({
  triggerUnauthorized: vi.fn()
}))

import { triggerUnauthorized } from '../../services/auth-handler.js'

describe('api client', () => {
  let apiClient

  beforeEach(async () => {
    clearStoredToken()
    apiClient = (await import('../client.js')).default
  })

  afterEach(() => {
    clearStoredToken()
    vi.restoreAllMocks()
  })

  it('injects Authorization header when token exists', async () => {
    setStoredToken('jwt-token')
    let capturedConfig = null
    const originalAdapter = apiClient.defaults.adapter
    apiClient.defaults.adapter = (config) => {
      capturedConfig = config
      return Promise.resolve({ data: {}, status: 200, statusText: 'OK', headers: {}, config })
    }

    await apiClient.get('/test-endpoint')
    apiClient.defaults.adapter = originalAdapter

    expect(capturedConfig.headers.Authorization).toBe('Bearer jwt-token')
  })

  it('delegates 401 handling to auth handler', async () => {
    await apiClient.interceptors.response.handlers[0].rejected({ response: { status: 401 } }).catch(() => {})
    expect(triggerUnauthorized).toHaveBeenCalled()
  })
})