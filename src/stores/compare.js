import { defineStore } from 'pinia'
import { getAICompareAnalysis, getCompareData, getRadarData } from '@/api/compare.js'
import { getStockList } from '@/api/stock.js'

function cleanSection(text) {
  return String(text || '')
    .replace(/^[\s:：-]+/, '')
    .replace(/[\s。；;]+$/, '')
    .trim()
}

function pickSection(content, patterns) {
  for (const pattern of patterns) {
    const matched = content.match(pattern)
    const value = cleanSection(matched?.[1] || '')
    if (value) {
      return value
    }
  }

  return ''
}

function parseAiSections(content) {
  const normalized = String(content || '').replace(/\r/g, '').trim()
  const firstBlock =
    normalized
      .split(/\n{2,}/)
      .map((item) => item.trim())
      .find(Boolean) || ''

  const summary = pickSection(normalized, [
    /摘要[:：]\s*([\s\S]*?)(?:亮点[:：]|风险[:：]|待验证问题[:：]|关键指标解释[:：]|$)/i,
    /Summary[:：]\s*([\s\S]*?)(?:Highlights[:：]|Risks[:：]|Open Questions[:：]|Key Metrics[:：]|$)/i
  ])

  return {
    full: normalized,
    summary: summary || cleanSection(firstBlock),
    winner: pickSection(normalized, [
      /Who Wins[:：]\s*([\s\S]*?)(?:Why[:：]|Best Fit[:：]|$)/i,
      /谁更强[:：]\s*([\s\S]*?)(?:为什么[:：]|适合什么场景[:：]|$)/i
    ]),
    reason: pickSection(normalized, [
      /Why[:：]\s*([\s\S]*?)(?:Best Fit[:：]|$)/i,
      /为什么[:：]\s*([\s\S]*?)(?:适合什么场景[:：]|$)/i,
      /亮点[:：]\s*([\s\S]*?)(?:风险[:：]|待验证问题[:：]|关键指标解释[:：]|$)/i
    ]),
    scenario: pickSection(normalized, [
      /Best Fit[:：]\s*([\s\S]*?)(?:Risks[:：]|Open Questions[:：]|Key Metrics[:：]|$)/i,
      /适合什么场景[:：]\s*([\s\S]*?)(?:风险[:：]|待验证问题[:：]|关键指标解释[:：]|$)/i
    ]),
    risk: pickSection(normalized, [
      /风险[:：]\s*([\s\S]*?)(?:待验证问题[:：]|关键指标解释[:：]|$)/i,
      /Risks[:：]\s*([\s\S]*?)(?:Open Questions[:：]|Key Metrics[:：]|$)/i
    ]),
    questions: pickSection(normalized, [
      /待验证问题[:：]\s*([\s\S]*?)(?:关键指标解释[:：]|$)/i,
      /Open Questions[:：]\s*([\s\S]*?)(?:Key Metrics[:：]|$)/i
    ]),
    indicators: pickSection(normalized, [
      /关键指标解释[:：]\s*([\s\S]*)$/i,
      /Key Metrics[:：]\s*([\s\S]*)$/i
    ])
  }
}

function averageMetric(companyAData, companyBData, key) {
  const left = Number(companyAData?.[key] || 0)
  const right = Number(companyBData?.[key] || 0)
  return Number(((left + right) / 2).toFixed(2))
}

function buildBenchmarkData(companyAData, companyBData) {
  if (!companyAData || !companyBData) {
    return null
  }

  return {
    revenue: averageMetric(companyAData, companyBData, 'revenue'),
    netProfit: averageMetric(companyAData, companyBData, 'netProfit'),
    roe: averageMetric(companyAData, companyBData, 'roe'),
    debtRatio: averageMetric(companyAData, companyBData, 'debtRatio'),
    yoyRevenue: averageMetric(companyAData, companyBData, 'yoyRevenue'),
    yoyNetProfit: averageMetric(companyAData, companyBData, 'yoyNetProfit')
  }
}

function emptyAiMeta() {
  return {
    provider: '',
    source: '',
    fallback: false,
    generatedAt: ''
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
    benchmarkName: '',
    benchmarkData: null,
    radarData: null,
    aiContent: '',
    aiSections: parseAiSections(''),
    aiMeta: emptyAiMeta(),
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
        this.error = error?.message || 'Failed to load compare options'
        throw error
      } finally {
        this.optionsLoading = false
      }
    },

    async fetchCompareData() {
      if (!this.companyA || !this.companyB) {
        this.companyAData = null
        this.companyBData = null
        this.benchmarkName = ''
        this.benchmarkData = null
        this.radarData = null
        this.aiContent = ''
        this.aiSections = parseAiSections('')
        this.aiMeta = emptyAiMeta()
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
        this.companyAData = compareResult.value.companyAData || null
        this.companyBData = compareResult.value.companyBData || null
        this.benchmarkName = compareResult.value.benchmarkName || 'Industry Benchmark'
        this.benchmarkData =
          compareResult.value.benchmarkData ||
          buildBenchmarkData(this.companyAData, this.companyBData)
      } else {
        this.companyAData = null
        this.companyBData = null
        this.benchmarkName = ''
        this.benchmarkData = null
        this.error = compareResult.reason?.message || 'Failed to load compare data'
      }

      if (radarResult.status === 'fulfilled') {
        this.radarData = radarResult.value
      } else {
        this.radarData = null
        this.error ||= radarResult.reason?.message || 'Failed to load radar data'
      }

      if (aiResult.status === 'fulfilled') {
        this.aiContent = aiResult.value.content || ''
        this.aiSections = parseAiSections(this.aiContent)
        this.aiMeta = {
          provider: aiResult.value.provider || '',
          source: aiResult.value.source || '',
          fallback: Boolean(aiResult.value.fallback),
          generatedAt: aiResult.value.generatedAt || ''
        }
      } else {
        this.aiContent = ''
        this.aiSections = parseAiSections('')
        this.aiMeta = emptyAiMeta()
        this.error ||= aiResult.reason?.message || 'Failed to load AI compare analysis'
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
