import { defineStore } from 'pinia'
import { searchStocks } from '@/api/stock.js'

let debounceTimer = null

function normalizeSearchInput(input, fallback = {}) {
  const params = typeof input === 'string' ? { keyword: input } : { ...(input || {}) }
  return {
    keyword: String(params.keyword || '').trim(),
    industry: params.industry || undefined,
    market: params.market || undefined,
    page: Number(params.page || fallback.page || 1),
    size: Number(params.size || fallback.size || 20)
  }
}

function hasSearchIntent(params) {
  return Boolean(params.keyword || params.industry || params.market)
}

function normalizePageResult(data, fallback) {
  if (Array.isArray(data)) {
    return {
      records: data,
      total: data.length,
      page: fallback.page,
      size: fallback.size
    }
  }

  return {
    records: Array.isArray(data?.records) ? data.records : [],
    total: Number(data?.total || 0),
    page: Number(data?.page || fallback.page),
    size: Number(data?.size || fallback.size)
  }
}

export const useSearchStore = defineStore('search', {
  state: () => ({
    keyword: '',
    results: [],
    total: 0,
    page: 1,
    size: 20,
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
    async search(input) {
      const params = normalizeSearchInput(input, { page: this.page, size: this.size })
      const requestId = this.activeRequestId + 1
      this.activeRequestId = requestId
      this.keyword = params.keyword
      this.error = ''

      if (!hasSearchIntent(params)) {
        this.results = []
        this.total = 0
        this.page = params.page
        this.size = params.size
        this.loading = false
        this.lastSource = 'idle'
        this.settledKeyword = ''
        return []
      }

      this.loading = true

      try {
        const data = await searchStocks(params)
        if (requestId !== this.activeRequestId) {
          return this.results
        }

        const pageResult = normalizePageResult(data, params)
        this.results = pageResult.records
        this.total = pageResult.total
        this.page = pageResult.page
        this.size = pageResult.size
        this.lastSource = 'api'
        this.settledKeyword = params.keyword
        return this.results
      } catch (error) {
        if (requestId !== this.activeRequestId) {
          return this.results
        }

        this.results = []
        this.total = 0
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
      this.total = 0
      this.page = 1
      this.size = 20
      this.loading = false
      this.error = ''
      this.lastSource = 'idle'
      this.activeRequestId = 0
      this.settledKeyword = ''
    }
  }
})
