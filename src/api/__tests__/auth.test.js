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
  })
})
