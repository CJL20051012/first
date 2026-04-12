import { defineStore } from 'pinia'
import { getAICompareAnalysis, getCompareData, getRadarData } from '@/api/compare.js'
import { getStockList } from '@/api/stock.js'

export const useCompareStore = defineStore('compare', {
  state: () => ({
    stockOptions: [],
    optionsLoading: false,
    optionsLoaded: false,
    companyA: null,
    companyB: null,
    companyAData: null,
    companyBData: null,
    radarData: null,
    aiContent: '',
    compareLoading: false,
    radarLoading: false,
    aiLoading: false,
    error: ''
  }),

  actions: {
    async fetchOptions(force = false) {
      if (this.optionsLoading || (this.optionsLoaded && !force)) {
        return this.stockOptions
      }

      this.optionsLoading = true
      this.error = ''

      try {
        const stocks = await getStockList()
        this.stockOptions = Array.isArray(stocks)
          ? stocks
              .filter((stock) => /^\d{6}$/.test(String(stock.code || '')))
              .map((stock) => ({
                name: stock.name,
                code: stock.code
              }))
          : []
        this.optionsLoaded = true
        this.ensureSelectedCompanies()
        return this.stockOptions
      } catch (error) {
        this.stockOptions = []
        this.optionsLoaded = false
        this.error = error?.message || '对比公司列表加载失败'
        throw error
      } finally {
        this.optionsLoading = false
      }
    },

    async fetchCompareData() {
      if (!this.companyA || !this.companyB) {
        this.companyAData = null
        this.companyBData = null
        this.radarData = null
        this.aiContent = ''
        return
      }

      this.compareLoading = true
      this.radarLoading = true
      this.aiLoading = true
      this.error = ''

      const [compareResult, radarResult, aiResult] = await Promise.allSettled([
        getCompareData(this.companyA.code, this.companyB.code),
        getRadarData(this.companyA.code, this.companyB.code),
        getAICompareAnalysis(this.companyA.code, this.companyB.code)
      ])

      if (compareResult.status === 'fulfilled') {
        this.companyAData = compareResult.value.companyAData
        this.companyBData = compareResult.value.companyBData
      } else {
        this.companyAData = null
        this.companyBData = null
        this.error = compareResult.reason?.message || '对比数据加载失败'
      }

      if (radarResult.status === 'fulfilled') {
        this.radarData = radarResult.value
      } else {
        this.radarData = null
        this.error ||= radarResult.reason?.message || '雷达图加载失败'
      }

      if (aiResult.status === 'fulfilled') {
        this.aiContent = aiResult.value.content || ''
      } else {
        this.aiContent = ''
        this.error ||= aiResult.reason?.message || 'AI 对比分析加载失败'
      }

      this.compareLoading = false
      this.radarLoading = false
      this.aiLoading = false
    },

    swapCompanies() {
      if (!this.companyA || !this.companyB) {
        return
      }

      const currentA = { ...this.companyA }
      this.companyA = { ...this.companyB }
      this.companyB = currentA
    },

    setCompanyA(company) {
      this.companyA = company ? { ...company } : null
      this.ensureSelectedCompanies()
    },

    setCompanyB(company) {
      this.companyB = company ? { ...company } : null
      this.ensureSelectedCompanies()
    },

    findStockOptionByCode(code) {
      return this.stockOptions.find((stock) => stock.code === code) || null
    },

    ensureSelectedCompanies() {
      const [firstOption, secondOption] = this.stockOptions

      if (!this.companyA && firstOption) {
        this.companyA = { ...firstOption }
      } else if (this.companyA && !this.findStockOptionByCode(this.companyA.code)) {
        this.stockOptions = [{ ...this.companyA }, ...this.stockOptions]
      }

      if (!this.companyB) {
        const fallback = secondOption || this.stockOptions.find((stock) => stock.code !== this.companyA?.code)
        this.companyB = fallback ? { ...fallback } : null
      } else if (this.companyB && !this.findStockOptionByCode(this.companyB.code)) {
        this.stockOptions = [...this.stockOptions, { ...this.companyB }]
      }

      if (this.companyA && this.companyB && this.companyA.code === this.companyB.code) {
        const alternative = this.stockOptions.find((stock) => stock.code !== this.companyA.code)
        if (alternative) {
          this.companyB = { ...alternative }
        }
      }
    }
  },

  getters: {
    loading: (state) => state.compareLoading || state.radarLoading || state.aiLoading
  }
})
