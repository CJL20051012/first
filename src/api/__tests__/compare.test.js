import { describe, expect, it } from 'vitest'
import { getAICompareAnalysis, getCompareData, getRadarData } from '../compare.js'
import { mockAICompareAnalysis, mockCompareData, mockRadarData } from '../mock.js'

describe('compare api', () => {
  it('returns mock compare data in test mode', async () => {
    await expect(getCompareData('600519', '000858')).resolves.toEqual(mockCompareData)
  })

  it('returns mock radar data in test mode', async () => {
    await expect(getRadarData('600519', '000858')).resolves.toEqual(mockRadarData)
  })

  it('returns AI content under a consistent content key', async () => {
    await expect(getAICompareAnalysis('600519', '000858')).resolves.toEqual({ content: mockAICompareAnalysis })
  })
})
