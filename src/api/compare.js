import apiClient from './client.js'
import { mockAICompareAnalysis, mockCompareData, mockRadarData } from './mock.js'

const compareApiMode = import.meta.env.MODE === 'test'
  ? 'mock'
  : (import.meta.env.VITE_COMPARE_API_MODE || 'real')

function requestCompareData(requester, mockData) {
  if (compareApiMode === 'mock') {
    return Promise.resolve(mockData)
  }

  if (compareApiMode !== 'real') {
    return Promise.reject(new Error(`Unsupported compare API mode: ${compareApiMode}`))
  }

  return requester()
}

export function getCompareData(codeA, codeB) {
  return requestCompareData(
    () => apiClient.post('/compare/analyze', { codeA, codeB }),
    mockCompareData
  )
}

export function getRadarData(codeA, codeB) {
  return requestCompareData(
    () => apiClient.post('/compare/radar', { codeA, codeB }),
    mockRadarData
  )
}

export function getAICompareAnalysis(codeA, codeB) {
  return requestCompareData(
    () => apiClient.post('/compare/ai-analysis', { codeA, codeB }),
    { content: mockAICompareAnalysis }
  )
}
