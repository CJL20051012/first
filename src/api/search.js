import apiClient from './client.js'
import { canUseDevFallback } from './dev-fallback.js'
import { stockUniverse } from '@/constants/figma-mock.js'

function buildFallbackViewpoints(params = {}) {
  const keyword = String(params.keyword || '').trim().toLowerCase()
  const records = stockUniverse
    .filter((item) => {
      if (!keyword) {
        return true
      }

      return [item.name, item.code, item.industry]
        .filter(Boolean)
        .some((value) => String(value).toLowerCase().includes(keyword))
    })
    .slice(0, Number(params.size || 4))
    .map((stock, index) => ({
      id: `fallback-${stock.code}`,
      title: `${stock.name} Financial View`,
      summary: `${stock.name} remains a matched name for the current keyword. Continue with detail, reports, and screener validation.`,
      tag: index % 2 === 0 ? 'Fundamental' : 'News',
      source: index % 2 === 0 ? 'Stock Search' : 'Local Fallback',
      stockCode: stock.code,
      to: `/stock/${stock.code}`,
      publishedAt: new Date(Date.now() - index * 3600_000).toISOString()
    }))

  return {
    records,
    total: records.length,
    page: Number(params.page || 1),
    size: Number(params.size || 4)
  }
}

export async function getSearchViewpoints(params = {}) {
  try {
    return await apiClient.get('/search/viewpoints', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return buildFallbackViewpoints(params)
    }

    throw error
  }
}
