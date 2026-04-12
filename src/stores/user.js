import { defineStore } from 'pinia'
import { getUserInfo, login as authLogin } from '@/api/auth.js'
import { addFavorite as addFavoriteRequest, getFavorites, getHistory, removeFavorite as removeFavoriteRequest } from '@/api/user.js'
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

function normalizeFavorite(item) {
  return {
    code: item.stockCode || item.code || '',
    name: item.stockName || item.name || '',
    time: item.createTime ? formatDate(item.createTime) : ''
  }
}

function normalizeHistory(item) {
  return {
    code: item.stockCode || item.code || '',
    name: item.stockName || item.name || '',
    time: item.createTime ? formatDate(item.createTime) : '',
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
    initializing: false
  }),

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
        throw new Error('登录失败，未收到 token')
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
      clearStoredToken()
    },

    async fetchFavorites(force = false) {
      if (!this.isLoggedIn) {
        this.favorites = []
        this.favoritesLoaded = false
        return []
      }

      if (this.favoritesLoading || (this.favoritesLoaded && !force)) {
        return this.favorites
      }

      this.favoritesLoading = true
      this.userDataError = ''

      try {
        const favorites = await getFavorites()
        this.favorites = Array.isArray(favorites) ? favorites.map(normalizeFavorite) : []
        this.favoritesLoaded = true
        return this.favorites
      } catch (error) {
        this.userDataError = error?.message || '收藏列表加载失败'
        throw error
      } finally {
        this.favoritesLoading = false
      }
    },

    async fetchHistory(force = false) {
      if (!this.isLoggedIn) {
        this.history = []
        this.historyLoaded = false
        return []
      }

      if (this.historyLoading || (this.historyLoaded && !force)) {
        return this.history
      }

      this.historyLoading = true
      this.userDataError = ''

      try {
        const history = await getHistory()
        this.history = Array.isArray(history) ? history.map(normalizeHistory) : []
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
        this.fetchFavorites(true),
        this.fetchHistory(true)
      ])

      if (favoritesResult.status === 'rejected') {
        this.userDataError = favoritesResult.reason?.message || '收藏列表加载失败'
      }

      if (historyResult.status === 'rejected' && !this.userDataError) {
        this.userDataError = historyResult.reason?.message || '历史记录加载失败'
      }
    },

    async addFavorite(stock) {
      const exists = this.favorites.some((item) => item.code === stock.code)
      if (exists) {
        return
      }

      await addFavoriteRequest(stock)
      this.favorites = [...this.favorites, { code: stock.code, name: stock.name, time: '' }]
      this.favoritesLoaded = true
    },

    async removeFavorite(code) {
      await removeFavoriteRequest(code)
      this.favorites = this.favorites.filter((item) => item.code !== code)
      this.favoritesLoaded = true
    }
  }
})
