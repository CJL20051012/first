import { defineStore } from 'pinia'
import { getUserInfo, login as authLogin } from '@/api/auth.js'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import {
  addFavorite as addFavoriteRequest,
  getFavorites,
  getHistory,
  getPreferences,
  removeFavorite as removeFavoriteRequest,
  saveResearchNote as saveResearchNoteRequest,
  updatePreferences
} from '@/api/user.js'
import { clearStoredToken, getStoredToken, setStoredToken } from '@/utils/auth-session.js'
import { formatDate } from '@/utils/format.js'

function createDefaultPreferences() {
  return {
    compactMode: false,
    chartPreference: 'line',
    updateTime: ''
  }
}

function normalizeUserInfo(userInfo) {
  if (!userInfo) {
    return null
  }

  return {
    ...userInfo,
    name: userInfo.nickname || userInfo.username || userInfo.name || '',
    role: typeof userInfo.role === 'string' ? userInfo.role.toUpperCase() : 'USER',
    registerDate: userInfo.createTime ? formatDate(userInfo.createTime) : userInfo.registerDate || ''
  }
}

function normalizePageResult(pageResult, fallbackPage = 1, fallbackSize = 20) {
  return {
    records: Array.isArray(pageResult?.records) ? pageResult.records : [],
    total: Number(pageResult?.total || 0),
    page: Number(pageResult?.page || fallbackPage),
    size: Number(pageResult?.size || fallbackSize)
  }
}

function normalizeFavorite(item) {
  const stockCode = item.stockCode || item.code || ''
  const stockName = item.stockName || item.name || ''

  return {
    code: stockCode,
    name: stockName,
    stockCode,
    stockName,
    tags: item.tags || '',
    note: item.note || '',
    researchStatus: item.researchStatus || 'watching',
    industry: item.industry || '',
    price: item.price ?? null,
    change: item.change ?? null,
    marketCap: item.marketCap ?? null,
    createTime: item.createTime || '',
    time: item.createTime ? formatDate(item.createTime) : item.time || ''
  }
}

function normalizeHistory(item) {
  return {
    code: item.stockCode || item.code || '',
    name: item.stockName || item.name || '',
    time: item.createTime ? formatDate(item.createTime) : item.time || '',
    createTime: item.createTime || '',
    keyword: item.keyword || ''
  }
}

function normalizePreferences(preferences) {
  return {
    compactMode: Boolean(preferences?.compactMode),
    chartPreference: preferences?.chartPreference || 'line',
    updateTime: preferences?.updateTime || ''
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    isLoggedIn: Boolean(getStoredToken()),
    userInfo: null,
    token: getStoredToken(),
    favorites: [],
    history: [],
    preferences: createDefaultPreferences(),
    favoritesLoading: false,
    historyLoading: false,
    preferencesLoading: false,
    preferencesSaving: false,
    favoritesLoaded: false,
    historyLoaded: false,
    preferencesLoaded: false,
    userDataError: '',
    initializing: false,
    favoritesPagination: {
      total: 0,
      page: 1,
      size: 20
    },
    historyPagination: {
      total: 0,
      page: 1,
      size: 20
    }
  }),

  getters: {
    favoriteCount: (state) => state.favoritesPagination.total,
    historyCount: (state) => state.historyPagination.total,
    isAdmin: (state) => state.isLoggedIn && state.userInfo?.role === 'ADMIN'
  },

  actions: {
    async initializeSession() {
      if (!this.token || this.initializing) {
        return
      }

      this.initializing = true
      this.isLoggedIn = true

      try {
        this.userInfo = normalizeUserInfo(await getUserInfo())
      } catch {
        this.logout()
      } finally {
        this.initializing = false
      }
    },

    async login(username, password) {
      const result = await authLogin(username, password)
      const token = result?.token

      if (!token) {
        throw new Error(AUTH_COPY.missingToken)
      }

      this.token = token
      this.isLoggedIn = true
      setStoredToken(token)
      this.userInfo = normalizeUserInfo(await getUserInfo())
      await this.refreshUserData()
      return result
    },

    logout() {
      this.token = null
      this.isLoggedIn = false
      this.userInfo = null
      this.favorites = []
      this.history = []
      this.preferences = createDefaultPreferences()
      this.favoritesLoading = false
      this.historyLoading = false
      this.preferencesLoading = false
      this.preferencesSaving = false
      this.favoritesLoaded = false
      this.historyLoaded = false
      this.preferencesLoaded = false
      this.userDataError = ''
      this.initializing = false
      this.favoritesPagination = { total: 0, page: 1, size: 20 }
      this.historyPagination = { total: 0, page: 1, size: 20 }
      clearStoredToken()
    },

    async fetchFavorites(options = {}) {
      const {
        page = this.favoritesPagination.page,
        size = this.favoritesPagination.size,
        force = false
      } = options

      if (!this.isLoggedIn) {
        this.favorites = []
        this.favoritesLoaded = false
        return []
      }

      const samePage =
        this.favoritesLoaded &&
        !force &&
        page === this.favoritesPagination.page &&
        size === this.favoritesPagination.size

      if (this.favoritesLoading || samePage) {
        return this.favorites
      }

      this.favoritesLoading = true
      this.userDataError = ''

      try {
        const pageResult = normalizePageResult(await getFavorites({ page, size }), page, size)
        this.favorites = pageResult.records.map(normalizeFavorite)
        this.favoritesPagination = {
          total: pageResult.total,
          page: pageResult.page,
          size: pageResult.size
        }
        this.favoritesLoaded = true
        return this.favorites
      } catch (error) {
        this.userDataError = error?.message || '自选股加载失败'
        throw error
      } finally {
        this.favoritesLoading = false
      }
    },

    async fetchHistory(options = {}) {
      const {
        page = this.historyPagination.page,
        size = this.historyPagination.size,
        force = false
      } = options

      if (!this.isLoggedIn) {
        this.history = []
        this.historyLoaded = false
        return []
      }

      const samePage =
        this.historyLoaded &&
        !force &&
        page === this.historyPagination.page &&
        size === this.historyPagination.size

      if (this.historyLoading || samePage) {
        return this.history
      }

      this.historyLoading = true
      this.userDataError = ''

      try {
        const pageResult = normalizePageResult(await getHistory({ page, size }), page, size)
        this.history = pageResult.records.map(normalizeHistory)
        this.historyPagination = {
          total: pageResult.total,
          page: pageResult.page,
          size: pageResult.size
        }
        this.historyLoaded = true
        return this.history
      } catch (error) {
        this.userDataError = error?.message || '订阅历史加载失败'
        throw error
      } finally {
        this.historyLoading = false
      }
    },

    async fetchPreferences(force = false) {
      if (!this.isLoggedIn) {
        this.preferences = createDefaultPreferences()
        this.preferencesLoaded = false
        return this.preferences
      }

      if (this.preferencesLoading || (this.preferencesLoaded && !force)) {
        return this.preferences
      }

      this.preferencesLoading = true

      try {
        this.preferences = normalizePreferences(await getPreferences())
        this.preferencesLoaded = true
        return this.preferences
      } finally {
        this.preferencesLoading = false
      }
    },

    async savePreferences(payload) {
      const nextPreferences = normalizePreferences({
        ...this.preferences,
        ...payload
      })

      this.preferencesSaving = true

      try {
        const result = await updatePreferences({
          compactMode: nextPreferences.compactMode,
          chartPreference: nextPreferences.chartPreference
        })
        if (result?.devFallback) {
          this.preferences = {
            ...nextPreferences,
            updateTime: new Date().toISOString()
          }
          this.preferencesLoaded = true
          return this.preferences
        }
        return await this.fetchPreferences(true)
      } finally {
        this.preferencesSaving = false
      }
    },

    async refreshUserData() {
      this.userDataError = ''

      const [favoritesResult, historyResult] = await Promise.allSettled([
        this.fetchFavorites({ page: 1, force: true }),
        this.fetchHistory({ page: 1, force: true })
      ])

      if (favoritesResult.status === 'rejected') {
        this.userDataError = favoritesResult.reason?.message || '自选股加载失败'
      }

      if (historyResult.status === 'rejected' && !this.userDataError) {
        this.userDataError = historyResult.reason?.message || '订阅历史加载失败'
      }
    },

    async addFavorite(stock) {
      await addFavoriteRequest(stock)
      await this.fetchFavorites({ page: 1, force: true })
    },

    async removeFavorite(code) {
      await removeFavoriteRequest(code)
      const targetPage = this.favorites.length === 1 ? Math.max(this.favoritesPagination.page - 1, 1) : this.favoritesPagination.page
      await this.fetchFavorites({ page: targetPage, force: true })
    },

    async saveResearchNote(payload) {
      await saveResearchNoteRequest(payload)

      this.favorites = this.favorites.map((item) =>
        item.code === payload.stockCode
          ? {
              ...item,
              tags: payload.tags || '',
              note: payload.note || '',
              researchStatus: payload.researchStatus || 'watching'
            }
          : item
      )
    }
  }
})
