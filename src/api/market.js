import apiClient from './client.js'
import { canUseDevFallback } from './dev-fallback.js'

export const fallbackMarketIndices = [
  { code: '000001', name: '上证指数', point: 3047.12, changePercent: -0.21 },
  { code: '399001', name: '深证成指', point: 9394.61, changePercent: 0.45 },
  { code: '399006', name: '创业板指', point: 1807.05, changePercent: 0.82 },
  { code: '000688', name: '科创50', point: 754.2, changePercent: -0.12 },
  { code: 'HSI', name: '恒生指数', point: 16723.92, changePercent: 1.18 }
]

export const fallbackHotSectors = [
  { sectorName: 'CPO 光模块', changePercent: 3.42, turnoverAmount: 145.2, leadingStock: '中际旭创', stockCount: 37 },
  { sectorName: '低空经济', changePercent: 2.15, turnoverAmount: 98.4, leadingStock: '万丰奥威', stockCount: 42 },
  { sectorName: '创新药', changePercent: -1.08, turnoverAmount: 212.8, leadingStock: '百济神州', stockCount: 56 },
  { sectorName: '存储芯片', changePercent: 1.84, turnoverAmount: 76.5, leadingStock: '兆易创新', stockCount: 28 },
  { sectorName: '高股息资产', changePercent: 0.12, turnoverAmount: 120.3, leadingStock: '中国神华', stockCount: 33 }
]

export async function getMarketIndices() {
  try {
    return await apiClient.get('/market/indices')
  } catch (error) {
    if (canUseDevFallback(error)) {
      return fallbackMarketIndices
    }

    throw error
  }
}

export async function getHotSectors(limit = 5) {
  try {
    return await apiClient.get('/market/sectors/hot', {
      params: { limit }
    })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return fallbackHotSectors.slice(0, Math.max(Number(limit || 5), 1))
    }

    throw error
  }
}
