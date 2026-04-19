import apiClient from './client.js'
import { canUseDevFallback, createDevPage } from './dev-fallback.js'
import { mockAIInterpretation, mockStockDetail } from './mock.js'
import { stockUniverse } from '@/constants/figma-mock.js'

const devStocks = stockUniverse.map((stock, index) => ({
  ...stock,
  factorScore: stock.score,
  pb: Number((1.4 + index * 0.35).toFixed(2)),
  debtRatio: Number((22 + index * 3.8).toFixed(2)),
  yoyRevenue: Number(stock.revenueGrowth || 0),
  yoyNetProfit: Number(((stock.revenueGrowth || 8) * 0.82).toFixed(2))
}))

function findDevStock(code) {
  const normalizedCode = String(code || '').trim()
  const detail = mockStockDetail[normalizedCode] || {}
  const stock = devStocks.find((item) => item.code === normalizedCode || item.symbol === normalizedCode) || devStocks[0]

  return {
    ...stock,
    ...detail,
    code: detail.code || stock.code,
    name: detail.name || stock.name,
    symbol: stock.symbol,
    industry: detail.industry || stock.industry,
    price: stock.price,
    factorScore: stock.factorScore,
    revenueGrowth: stock.revenueGrowth,
    yoyRevenue: stock.yoyRevenue,
    yoyNetProfit: stock.yoyNetProfit,
    roe: detail.roe || stock.roe,
    pe: detail.pe || stock.pe,
    pb: detail.pb || stock.pb,
    debtRatio: stock.debtRatio
  }
}

function createFinancialData(code, year = 2024) {
  const stock = findDevStock(code)
  const numericYear = Number(year || 2024)
  const yearOffset = Math.max(0, 2024 - numericYear)
  const scale = Math.max(0.68, 1 - yearOffset * 0.09)
  const revenue = Number((850 + Number(stock.factorScore || 70) * 8.5).toFixed(2))
  const netProfit = Number((revenue * (0.16 + Number(stock.roe || 12) / 360)).toFixed(2))

  return {
    year: numericYear,
    revenue: Number((revenue * scale).toFixed(2)),
    netProfit: Number((netProfit * scale).toFixed(2)),
    grossMargin: Number((0.32 + Number(stock.roe || 12) / 220).toFixed(4)),
    netMargin: Number((netProfit / revenue).toFixed(4)),
    roe: Number((Number(stock.roe || 12) / 100).toFixed(4)),
    debtRatio: Number((Number(stock.debtRatio || 32) / 100).toFixed(4)),
    yoyRevenue: Number((Number(stock.revenueGrowth || 8) / 100).toFixed(4)),
    yoyNetProfit: Number((Number(stock.yoyNetProfit || 6) / 100).toFixed(4)),
    operatingCashFlow: Number((netProfit * scale * 1.18).toFixed(2))
  }
}

function createFinancialTrend(code) {
  return [2021, 2022, 2023, 2024].map((year) => createFinancialData(code, year))
}

function normalizeSearchParams(params = {}) {
  return typeof params === 'string' ? { keyword: params } : { ...params }
}

function matchesDevMarket(stock, market) {
  const normalizedMarket = String(market || '').trim().toLowerCase()
  if (!normalizedMarket) {
    return true
  }
  if (['a', 'a股', 'a-share'].includes(normalizedMarket)) {
    return /^\d{6}$/.test(String(stock.code || ''))
  }

  const candidates = [
    stock.market,
    stock.exchange,
    stock.symbol?.split('.')[1]
  ]
    .filter(Boolean)
    .map((value) => String(value).trim().toLowerCase())

  return candidates.some((candidate) => candidate === normalizedMarket || candidate.includes(normalizedMarket))
}

function searchDevStocks(params = {}) {
  const query = normalizeSearchParams(params)
  const normalizedKeyword = String(query.keyword || '').trim().toLowerCase()
  const industry = String(query.industry || '').trim()
  const market = String(query.market || '').trim()

  if (!normalizedKeyword && !industry && !market) {
    return createDevPage([], query)
  }

  const records = devStocks.filter((stock) => {
    const matchesKeyword = !normalizedKeyword || [stock.name, stock.code, stock.symbol, stock.industry]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(normalizedKeyword))
    const matchesIndustry = !industry || String(stock.industry || '').includes(industry)

    return matchesKeyword && matchesIndustry && matchesDevMarket(stock, market)
  })

  return createDevPage(records, query)
}

function screenDevStocks(params = {}) {
  const keyword = String(params.keyword || '').trim().toLowerCase()
  const industry = String(params.industry || '').trim()
  const minRoe = Number(params.minRoe || 0)
  const maxDebtRatio = Number(params.maxDebtRatio || 0)
  const minYoyRevenue = Number(params.minYoyRevenue || 0)
  const minYoyNetProfit = Number(params.minYoyNetProfit || 0)
  const minFactorScore = Number(params.minFactorScore || 0)

  const records = devStocks
    .filter((stock) => {
      const matchesKeyword = !keyword || [stock.name, stock.code, stock.symbol, stock.industry]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword))
      const matchesIndustry = !industry || stock.industry.includes(industry)
      const matchesRoe = !minRoe || Number(stock.roe || 0) >= minRoe
      const matchesDebt = !maxDebtRatio || Number(stock.debtRatio || 0) <= maxDebtRatio
      const matchesRevenue = !minYoyRevenue || Number(stock.revenueGrowth || 0) >= minYoyRevenue
      const matchesProfit = !minYoyNetProfit || Number(stock.yoyNetProfit || 0) >= minYoyNetProfit
      const matchesScore = !minFactorScore || Number(stock.factorScore || 0) >= minFactorScore

      return (
        matchesKeyword &&
        matchesIndustry &&
        matchesRoe &&
        matchesDebt &&
        matchesRevenue &&
        matchesProfit &&
        matchesScore
      )
    })
    .sort((first, second) => {
      const sortKey = params.sortBy === 'factorScore' ? 'factorScore' : params.sortBy
      const direction = params.order === 'asc' ? 1 : -1
      return (Number(first[sortKey] || 0) - Number(second[sortKey] || 0)) * direction
    })

  return createDevPage(records, params)
}

export async function getStockList() {
  try {
    return await apiClient.get('/stock/list')
  } catch (error) {
    if (canUseDevFallback(error)) {
      return devStocks
    }

    throw error
  }
}

export async function getStockDetail(code) {
  try {
    return await apiClient.get(`/stock/detail/${code}`)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return findDevStock(code)
    }

    throw error
  }
}

export async function getFinancialData(code, year) {
  try {
    return await apiClient.get(`/stock/financial/${code}`, { params: { year } })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createFinancialData(code, year)
    }

    throw error
  }
}

export async function getFinancialTrend(code) {
  try {
    return await apiClient.get(`/stock/financial-trend/${code}`)
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createFinancialTrend(code)
    }

    throw error
  }
}

export async function getAIInterpretation(code, year) {
  try {
    return await apiClient.post('/ai/interpret', { stockCode: code, year })
  } catch (error) {
    if (canUseDevFallback(error)) {
      const stock = findDevStock(code)
      return {
        content: mockAIInterpretation[stock.code] || `${stock.name} 当前财务表现整体稳健，可结合 ROE、营收增速和负债率继续跟踪。`,
        provider: 'local-dev',
        source: 'dev-mock',
        fallback: true,
        generatedAt: new Date().toISOString()
      }
    }

    throw error
  }
}

export async function searchStocks(params = {}) {
  const query = normalizeSearchParams(params)

  try {
    return await apiClient.get('/stock/search', { params: query })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return searchDevStocks(query)
    }

    throw error
  }
}

export async function screenStocks(params = {}) {
  try {
    return await apiClient.get('/stock/screener', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return screenDevStocks(params)
    }

    throw error
  }
}
