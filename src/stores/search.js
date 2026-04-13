import { defineStore } from 'pinia'
import { searchStocks } from '@/api/stock.js'

let debounceTimer = null

export const useSearchStore = defineStore('search', {
  state: () => ({
    keyword: '',
    results: [],
    loading: false,
    error: '',
    lastSource: 'idle',
    activeRequestId: 0,
    settledKeyword: ''
  }),

  getters: {
    isEmptyState: (state) =>
      !state.loading && !state.error && Boolean(state.keyword) && state.results.length === 0
  },

  actions: {
    async search(keyword) {
      const query = keyword.trim()
      const requestId = this.activeRequestId + 1
      this.activeRequestId = requestId
      this.keyword = query
      this.error = ''

      if (!query) {
        this.results = []
        this.loading = false
        this.lastSource = 'idle'
        this.settledKeyword = ''
        return []
      }

      this.loading = true

      try {
        const data = await searchStocks(query)
        if (requestId !== this.activeRequestId) {
          return this.results
        }

        this.results = Array.isArray(data) ? data : []
        this.lastSource = 'api'
        this.settledKeyword = query
        return this.results
      } catch (error) {
        if (requestId !== this.activeRequestId) {
          return this.results
        }

        this.results = []
        this.error = error?.message || '搜索失败，请稍后重试'
        this.lastSource = 'error'
        throw error
      } finally {
        if (requestId === this.activeRequestId) {
          this.loading = false
        }
      }
    },

    searchDebounced(keyword, delay = 320) {
      clearTimeout(debounceTimer)

      return new Promise((resolve, reject) => {
        debounceTimer = setTimeout(() => {
          this.search(keyword).then(resolve).catch(reject)
        }, delay)
      })
    },

    reset() {
      clearTimeout(debounceTimer)
      this.keyword = ''
      this.results = []
      this.loading = false
      this.error = ''
      this.lastSource = 'idle'
      this.activeRequestId = 0
      this.settledKeyword = ''
    }
  }
})
