import { defineStore } from 'pinia'
import { getAICompareAnalysis, getCompareData, getRadarData } from '@/api/compare.js'
import { getStockList } from '@/api/stock.js'

function parseAiSections(content) {
  const normalized = String(content || '')
  const who = normalized.match(/谁更强：([\s\S]*?)。为什么：/)
  const why = normalized.match(/为什么：([\s\S]*?)。适合什么场景：/)
  const scene = normalized.match(/适合什么场景：([\s\S]*)$/)

  return {
    full: normalized,
    winner: who?.[1]?.trim() || '',
    reason: why?.[1]?.trim() || '',
    scenario: scene?.[1]?.trim() || ''
  }
}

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
    aiSections: {
      full: '',
      winner: '',
      reason: '',
      scenario: ''
    },
    compareLoading: false,
    radarLoading: false,
    aiLoading: false,
    error: '',
    selectedYear: 2024
  }),

  getters: {
    loading: (state) => state.compareLoading || state.radarLoading || state.aiLoading,
    yearOptions: () => [2024, 2023, 2022, 2021, 2020, 2019]
  },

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
        this.aiSections = parseAiSections('')
        return
      }

      this.compareLoading = true
      this.radarLoading = true
      this.aiLoading = true
      this.error = ''

      const [compareResult, radarResult, aiResult] = await Promise.allSettled([
        getCompareData(this.companyA.code, this.companyB.code, this.selectedYear),
        getRadarData(this.companyA.code, this.companyB.code, this.selectedYear),
        getAICompareAnalysis(this.companyA.code, this.companyB.code, this.selectedYear)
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
        this.aiSections = parseAiSections(this.aiContent)
      } else {
        this.aiContent = ''
        this.aiSections = parseAiSections('')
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

    setSelectedYear(year) {
      this.selectedYear = Number(year) || this.selectedYear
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
        const fallback =
          secondOption || this.stockOptions.find((stock) => stock.code !== this.companyA?.code)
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
  }
})
