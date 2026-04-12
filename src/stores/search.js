import { defineStore } from 'pinia'
import { searchStocks } from '@/api/stock.js'

export const useSearchStore = defineStore('search', {
  state: () => ({
    keyword: '',
    results: [],
    loading: false,
    error: '',
    lastSource: 'idle'
  }),

  actions: {
    async search(keyword) {
      const query = keyword.trim()
      this.keyword = query
      this.error = ''

      if (!query) {
        this.results = []
        this.loading = false
        this.lastSource = 'idle'
        return []
      }

      this.loading = true
      try {
        const data = await searchStocks(query)
        this.results = Array.isArray(data) ? data : []
        this.lastSource = 'api'
        return this.results
      } catch (error) {
        this.results = []
        this.error = error?.message || '搜索失败，请稍后重试'
        this.lastSource = 'error'
        throw error
      } finally {
        this.loading = false
      }
    },

    reset() {
      this.keyword = ''
      this.results = []
      this.loading = false
      this.error = ''
      this.lastSource = 'idle'
    }
  }
})
