import { defineStore } from 'pinia'
import { getFinancialData, getFinancialTrend, getStockDetail, getStockList } from '@/api/stock.js'

export const useStockStore = defineStore('stock', {
  state: () => ({
    hotStocks: [],
    hotStocksLoading: false,
    hotStocksError: '',
    currentStock: null,
    financialTrend: [],
    financialDataByYear: {},
    detailLoading: false,
    detailError: '',
    trendLoading: false,
    trendError: '',
    selectedYear: 2024,
    selectedTab: 'profitability'
  }),

  actions: {
    async fetchHotStocks() {
      this.hotStocksLoading = true
      this.hotStocksError = ''

      try {
        const stocks = await getStockList()
        this.hotStocks = Array.isArray(stocks) ? stocks : []
        return this.hotStocks
      } catch (error) {
        this.hotStocks = []
        this.hotStocksError = error?.message || '热门股票加载失败'
        throw error
      } finally {
        this.hotStocksLoading = false
      }
    },

    async fetchStockData(code) {
      this.detailLoading = true
      this.trendLoading = true
      this.detailError = ''
      this.trendError = ''

      const [detailResult, trendResult] = await Promise.allSettled([
        getStockDetail(code),
        getFinancialTrend(code)
      ])

      if (detailResult.status !== 'fulfilled') {
        this.resetDetailState()
        this.detailError = detailResult.reason?.message || '股票详情加载失败'
        return
      }

      this.currentStock = detailResult.value
      this.detailLoading = false

      if (trendResult.status === 'fulfilled') {
        const trend = Array.isArray(trendResult.value)
          ? [...trendResult.value].sort((a, b) => a.year - b.year)
          : []

        this.financialTrend = trend
        this.financialDataByYear = Object.fromEntries(trend.map((item) => [item.year, item]))

        if (trend.length > 0 && !this.financialDataByYear[this.selectedYear]) {
          this.selectedYear = trend[trend.length - 1].year
        }
      } else {
        this.financialTrend = []
        this.financialDataByYear = {}
        this.trendError = trendResult.reason?.message || '财务趋势加载失败'
      }

      this.trendLoading = false
    },

    async fetchFinancialYear(code, year, force = false) {
      const numericYear = Number(year)
      if (!code || !numericYear) {
        return null
      }

      if (!force && this.financialDataByYear[numericYear]) {
        return this.financialDataByYear[numericYear]
      }

      const financial = await getFinancialData(code, numericYear)
      if (financial) {
        const normalizedYear = Number(financial.year || numericYear)
        this.financialDataByYear = {
          ...this.financialDataByYear,
          [normalizedYear]: financial
        }
        this.financialTrend = Object.values(this.financialDataByYear).sort((left, right) => {
          return Number(left?.year || 0) - Number(right?.year || 0)
        })
      }

      return financial
    },

    resetDetailState() {
      this.currentStock = null
      this.financialTrend = []
      this.financialDataByYear = {}
      this.detailLoading = false
      this.detailError = ''
      this.trendLoading = false
      this.trendError = ''
    },

    setYear(year) {
      this.selectedYear = Number(year) || this.selectedYear
    },

    setTab(tab) {
      this.selectedTab = tab
    }
  },

  getters: {
    financialLoading: (state) => state.detailLoading || state.trendLoading,
    financialError: (state) => state.detailError || state.trendError
  }
})
