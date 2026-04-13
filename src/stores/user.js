import { defineStore } from 'pinia'
import { getUserInfo, login as authLogin } from '@/api/auth.js'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import {
  addFavorite as addFavoriteRequest,
  getFavorites,
  getHistory,
  removeFavorite as removeFavoriteRequest,
  saveResearchNote as saveResearchNoteRequest
} from '@/api/user.js'
import { clearStoredToken, getStoredToken, setStoredToken } from '@/utils/auth-session.js'
import { formatDate } from '@/utils/format.js'

function normalizeUserInfo(userInfo) {
  if (!userInfo) {
    return null
  }

  return {
    ...userInfo,
    name: userInfo.nickname || userInfo.username || '',
    registerDate: userInfo.createTime ? formatDate(userInfo.createTime) : ''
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
  return {
    code: item.stockCode || item.code || '',
    name: item.stockName || item.name || '',
    tags: item.tags || '',
    note: item.note || '',
    researchStatus: item.researchStatus || 'watching',
    createTime: item.createTime || '',
    time: item.createTime ? formatDate(item.createTime) : ''
  }
}

function normalizeHistory(item) {
  return {
    code: item.stockCode || item.code || '',
    name: item.stockName || item.name || '',
    time: item.createTime ? formatDate(item.createTime) : '',
    createTime: item.createTime || '',
    keyword: item.keyword || ''
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    isLoggedIn: Boolean(getStoredToken()),
    userInfo: null,
    token: getStoredToken(),
    favorites: [],
    history: [],
    favoritesLoading: false,
    historyLoading: false,
    favoritesLoaded: false,
    historyLoaded: false,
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
    historyCount: (state) => state.historyPagination.total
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
    },

    logout() {
      this.token = null
      this.isLoggedIn = false
      this.userInfo = null
      this.favorites = []
      this.history = []
      this.favoritesLoading = false
      this.historyLoading = false
      this.favoritesLoaded = false
      this.historyLoaded = false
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
        this.userDataError = error?.message || '观察池加载失败'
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
        this.userDataError = error?.message || '历史记录加载失败'
        throw error
      } finally {
        this.historyLoading = false
      }
    },

    async refreshUserData() {
      this.userDataError = ''

      const [favoritesResult, historyResult] = await Promise.allSettled([
        this.fetchFavorites({ page: 1, force: true }),
        this.fetchHistory({ page: 1, force: true })
      ])

      if (favoritesResult.status === 'rejected') {
        this.userDataError = favoritesResult.reason?.message || '观察池加载失败'
      }

      if (historyResult.status === 'rejected' && !this.userDataError) {
        this.userDataError = historyResult.reason?.message || '历史记录加载失败'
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
