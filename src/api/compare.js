import apiClient from './client.js'
import {
  mockAICompareAnalysis,
  mockCompareData,
  mockDetailedCompareReport,
  mockRadarData
} from './mock.js'

const compareApiMode =
  import.meta.env.MODE === 'test' ? 'mock' : (import.meta.env.VITE_COMPARE_API_MODE || 'real')

function requestCompareData(requester, mockData) {
  if (compareApiMode === 'mock') {
    return Promise.resolve(mockData)
  }

  if (compareApiMode !== 'real') {
    return Promise.reject(new Error(`Unsupported compare API mode: ${compareApiMode}`))
  }

  return requester()
}

function buildPayload(codeA, codeB, year) {
  return {
    codeA,
    codeB,
    ...(year ? { year } : {})
  }
}

export function getCompareData(codeA, codeB, year) {
  return requestCompareData(
    () => apiClient.post('/compare/analyze', buildPayload(codeA, codeB, year)),
    mockCompareData
  )
}

export function getRadarData(codeA, codeB, year) {
  return requestCompareData(
    () => apiClient.post('/compare/radar', buildPayload(codeA, codeB, year)),
    mockRadarData
  )
}

export function getAICompareAnalysis(codeA, codeB, year) {
  return requestCompareData(
    () => apiClient.post('/compare/ai-analysis', buildPayload(codeA, codeB, year)),
    { content: mockAICompareAnalysis }
  )
}

export function getDetailedCompareReport(codeA, codeB, year) {
  return requestCompareData(
    () => apiClient.post('/compare/detailed-report', buildPayload(codeA, codeB, year)),
    {
      content: mockDetailedCompareReport,
      provider: 'mock',
      source: 'mock',
      fallback: false,
      generatedAt: new Date().toISOString()
    }
  )
}
