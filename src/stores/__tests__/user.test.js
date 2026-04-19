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
  getHistory: vi.fn(),
  getPreferences: vi.fn(),
  updatePreferences: vi.fn(),
  saveResearchNote: vi.fn()
}))

import { getUserInfo, login as authLogin } from '../../api/auth.js'
import {
  addFavorite,
  getFavorites,
  getHistory,
  getPreferences,
  removeFavorite,
  updatePreferences
} from '../../api/user.js'

describe('user store', () => {
  let store

  beforeEach(() => {
    localStorage.clear()
    vi.resetAllMocks()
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

  it('logs in with a dev mock token and keeps the session usable when user data fails', async () => {
    authLogin.mockResolvedValue({ token: 'dev-mock-token:alice', devFallback: true })
    getUserInfo.mockResolvedValue({ username: 'alice', nickname: 'Alice', role: 'USER' })
    getFavorites.mockRejectedValue(new Error('favorites backend unavailable'))
    getHistory.mockRejectedValue(new Error('history backend unavailable'))

    await store.login('alice', 'password123')

    expect(store.isLoggedIn).toBe(true)
    expect(store.token).toBe('dev-mock-token:alice')
    expect(localStorage.getItem('token')).toBe('dev-mock-token:alice')
    expect(store.userInfo.name).toBe('Alice')
    expect(store.userDataError).toBeTruthy()
  })

  it('keeps favorite dto fields for sidebar and legacy consumers', async () => {
    store.isLoggedIn = true
    getFavorites.mockResolvedValue({
      records: [
        {
          stockCode: '600519',
          stockName: 'Moutai',
          industry: 'Baijiu',
          price: 1684.2,
          change: -0.85,
          marketCap: 2100000000000,
          createTime: '2024-01-15T00:00:00'
        }
      ],
      total: 1,
      page: 1,
      size: 20
    })

    await store.fetchFavorites({ page: 1, force: true })

    expect(store.favorites[0]).toMatchObject({
      code: '600519',
      name: 'Moutai',
      stockCode: '600519',
      stockName: 'Moutai',
      industry: 'Baijiu',
      price: 1684.2,
      change: -0.85,
      marketCap: 2100000000000
    })
  })

  it('adds and removes favorites', async () => {
    store.isLoggedIn = true
    addFavorite.mockResolvedValue(undefined)
    removeFavorite.mockResolvedValue(undefined)

    await store.addFavorite({ code: '600519', name: '贵州茅台' })
    await store.removeFavorite('600519')

    expect(store.favorites).toEqual([])
  })

  it('loads and saves preferences', async () => {
    store.isLoggedIn = true
    getPreferences
      .mockResolvedValueOnce({
        compactMode: true,
        chartPreference: 'bar',
        updateTime: '2026-04-17T11:05:00'
      })
      .mockResolvedValueOnce({
        compactMode: false,
        chartPreference: 'line',
        updateTime: '2026-04-17T11:10:00'
      })
    updatePreferences.mockResolvedValue(undefined)

    await store.fetchPreferences(true)
    expect(store.preferences).toMatchObject({
      compactMode: true,
      chartPreference: 'bar'
    })

    const savedPreferences = await store.savePreferences({
      compactMode: false,
      chartPreference: 'line'
    })

    expect(updatePreferences).toHaveBeenCalledWith({
      compactMode: false,
      chartPreference: 'line'
    })
    expect(savedPreferences).toMatchObject({
      compactMode: false,
      chartPreference: 'line'
    })
  })

  it('resets preferences on logout', () => {
    store.isLoggedIn = true
    store.preferences = {
      compactMode: true,
      chartPreference: 'bar',
      updateTime: '2026-04-17T11:05:00'
    }
    store.preferencesLoaded = true

    store.logout()

    expect(store.preferences).toEqual({
      compactMode: false,
      chartPreference: 'line',
      updateTime: ''
    })
    expect(store.preferencesLoaded).toBe(false)
  })
})
