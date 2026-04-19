import { defineStore } from 'pinia'
import { screenStocks } from '@/api/stock.js'

function defaultFilters() {
  return {
    keyword: '',
    industry: '',
    minRoe: '',
    maxDebtRatio: '',
    minYoyRevenue: '',
    minYoyNetProfit: '',
    minFactorScore: '',
    minPe: '',
    maxPe: '',
    market: '',
    sortBy: 'factorScore',
    order: 'desc',
    page: 1,
    size: 12
  }
}

function toQueryValue(value) {
  return value === '' || value == null ? undefined : value
}

export const useScreenerStore = defineStore('screener', {
  state: () => ({
    filters: defaultFilters(),
    results: [],
    total: 0,
    loading: false,
    error: '',
    loaded: false
  }),

  getters: {
    totalPages: (state) => Math.max(1, Math.ceil(state.total / state.filters.size))
  },

  actions: {
    async fetchResults() {
      this.loading = true
      this.error = ''

      try {
        const result = await screenStocks({
          keyword: toQueryValue(this.filters.keyword?.trim()),
          industry: toQueryValue(this.filters.industry?.trim()),
          minRoe: toQueryValue(this.filters.minRoe),
          maxDebtRatio: toQueryValue(this.filters.maxDebtRatio),
          minYoyRevenue: toQueryValue(this.filters.minYoyRevenue),
          minYoyNetProfit: toQueryValue(this.filters.minYoyNetProfit),
          minFactorScore: toQueryValue(this.filters.minFactorScore),
          minPe: toQueryValue(this.filters.minPe),
          maxPe: toQueryValue(this.filters.maxPe),
          market: toQueryValue(this.filters.market?.trim()),
          sortBy: this.filters.sortBy,
          order: this.filters.order,
          page: this.filters.page,
          size: this.filters.size
        })

        this.results = Array.isArray(result?.records) ? result.records : []
        this.total = Number(result?.total || 0)
        this.filters.page = Number(result?.page || this.filters.page)
        this.filters.size = Number(result?.size || this.filters.size)
        this.loaded = true
        return this.results
      } catch (error) {
        this.results = []
        this.total = 0
        this.error = error?.message || '筛选结果加载失败'
        throw error
      } finally {
        this.loading = false
      }
    },

    updateFilter(key, value) {
      this.filters[key] = value
    },

    setPage(page) {
      this.filters.page = page
    },

    resetFilters() {
      this.filters = defaultFilters()
    }
  }
})
