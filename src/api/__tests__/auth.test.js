import { describe, it, expect, vi, beforeEach } from 'vitest'
import { login, register, getUserInfo } from '../auth.js'
import apiClient from '../client.js'

vi.mock('../client.js', () => ({
  default: {
    post: vi.fn(),
    get: vi.fn()
  }
}))

describe('AuthAPI', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('login', () => {
    it('should call apiClient.post with /user/login and credentials', async () => {
      const mockResponse = { token: 'test-jwt-token' }
      apiClient.post.mockResolvedValue(mockResponse)

      const result = await login('testuser', 'password123')

      expect(apiClient.post).toHaveBeenCalledWith('/user/login', {
        username: 'testuser',
        password: 'password123'
      })
      expect(result).toEqual(mockResponse)
    })

    it('returns a dev mock token when the backend is unavailable in dev', async () => {
      apiClient.post.mockRejectedValue(Object.assign(new Error('Network Error'), { code: 'ERR_NETWORK' }))

      const result = await login('dev-user', 'password123')

      expect(result).toMatchObject({
        token: 'dev-mock-token:dev-user',
        devFallback: true
      })
      expect(result.user.username).toBe('dev-user')
    })

    it('does not fall back for backend business errors', async () => {
      const businessError = Object.assign(new Error('用户名或密码错误'), {
        response: {
          status: 401,
          data: { message: '用户名或密码错误' }
        }
      })
      apiClient.post.mockRejectedValue(businessError)

      await expect(login('testuser', 'bad-password')).rejects.toBe(businessError)
    })
  })

  describe('register', () => {
    it('should call apiClient.post with /user/register and credentials', async () => {
      const mockResponse = { message: 'success' }
      apiClient.post.mockResolvedValue(mockResponse)

      const result = await register('newuser', 'newpass123')

      expect(apiClient.post).toHaveBeenCalledWith('/user/register', {
        username: 'newuser',
        password: 'newpass123'
      })
      expect(result).toEqual(mockResponse)
    })
  })

  describe('getUserInfo', () => {
    it('should call apiClient.get with /user/info', async () => {
      const mockResponse = { id: 1, username: 'testuser', nickname: 'Test', avatar: '', createTime: '2024-01-01' }
      apiClient.get.mockResolvedValue(mockResponse)

      const result = await getUserInfo()

      expect(apiClient.get).toHaveBeenCalledWith('/user/info')
      expect(result).toEqual(mockResponse)
    })

    it('returns mock user info when the backend is unavailable in dev', async () => {
      apiClient.get.mockRejectedValue(Object.assign(new Error('ECONNREFUSED'), { code: 'ECONNREFUSED' }))

      const result = await getUserInfo()

      expect(result.username).toBeTruthy()
      expect(result.role).toBe('USER')
    })
  })
})
