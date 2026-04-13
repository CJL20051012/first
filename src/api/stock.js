import apiClient from './client.js'

export function getStockList() {
  return apiClient.get('/stock/list')
}

export function getStockDetail(code) {
  return apiClient.get(`/stock/detail/${code}`)
}

export function getFinancialData(code, year) {
  return apiClient.get(`/stock/financial/${code}`, { params: { year } })
}

export function getFinancialTrend(code) {
  return apiClient.get(`/stock/financial-trend/${code}`)
}

export function getAIInterpretation(code, year) {
  return apiClient.post('/ai/interpret', { stockCode: code, year })
}

export function searchStocks(keyword) {
  return apiClient.get('/stock/search', { params: { keyword } })
}

export function screenStocks(params = {}) {
  return apiClient.get('/stock/screener', { params })
}
