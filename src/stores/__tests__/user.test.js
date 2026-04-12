import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useUserStore } from '../user.js'

vi.mock('../../api/auth.js', () => ({
  login: vi.fn(),
  getUserInfo: vi.fn()
}))

vi.mock('../../api/user.js', () => ({
  getFavorites: vi.fn(),
  addFavorite: vi.fn(),
  removeFavorite: vi.fn(),
  getHistory: vi.fn()
}))

import { getUserInfo, login as authLogin } from '../../api/auth.js'
import { addFavorite, getFavorites, getHistory, removeFavorite } from '../../api/user.js'

describe('user store', () => {
  let store

  beforeEach(() => {
    localStorage.clear()
    vi.clearAllMocks()
    setActivePinia(createPinia())
    store = useUserStore()
  })

  it('logs in and loads profile', async () => {
    authLogin.mockResolvedValue({ token: 'jwt-token' })
    getUserInfo.mockResolvedValue({ username: 'alice', nickname: 'Alice', createTime: '2024-01-15T00:00:00' })
    getFavorites.mockResolvedValue([])
    getHistory.mockResolvedValue([])

    await store.login('alice', 'password123')

    expect(store.userInfo.name).toBe('Alice')
    expect(store.isLoggedIn).toBe(true)
  })

  it('adds and removes favorites', async () => {
    store.isLoggedIn = true
    addFavorite.mockResolvedValue(undefined)
    removeFavorite.mockResolvedValue(undefined)

    await store.addFavorite({ code: '600519', name: '贵州茅台' })
    await store.removeFavorite('600519')

    expect(store.favorites).toEqual([])
  })
})