import apiClient from './client.js'
import { canUseDevFallback } from './dev-fallback.js'
import { stockUniverse } from '@/constants/figma-mock.js'

function buildFallbackSignals(limit = 4) {
  return stockUniverse.slice(0, limit).map((stock, index) => ({
    time: ['09:42', '09:27', '09:15', '08:58'][index] || '09:00',
    type: index % 2 === 0 ? 'AI Earnings Read' : 'Sector Signal',
    text:
      index % 2 === 0
        ? `${stock.name}(${stock.code}) score ${stock.score}, keep tracking ROE and revenue growth.`
        : `${stock.industry} remains active, related names can be checked from search results.`,
    to: index % 2 === 0 ? `/stock/${stock.code}` : `/search?q=${encodeURIComponent(stock.industry)}`
  }))
}

export async function getAISignals(limit = 4) {
  try {
    return await apiClient.get('/ai/signals', { params: { limit } })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return buildFallbackSignals(limit)
    }

    throw error
  }
}
