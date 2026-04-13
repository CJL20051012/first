import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useResearchReportStore } from '../research-report.js'

vi.mock('@/api/research.js', () => ({
  getResearchReport: vi.fn(),
  getResearchReports: vi.fn(),
  getResearchReportSnapshot: vi.fn(),
  saveResearchReport: vi.fn()
}))

import {
  getResearchReport,
  getResearchReports,
  getResearchReportSnapshot,
  saveResearchReport
} from '@/api/research.js'

describe('research report store', () => {
  let store
  let clickSpy

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    store = useResearchReportStore()
    clickSpy = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {})
    URL.createObjectURL = vi.fn(() => 'blob:report')
    URL.revokeObjectURL = vi.fn()
  })

  it('generates, saves, lists, and fetches report detail snapshots', async () => {
    const report = {
      summary: '摘要',
      companyProfile: '公司概况',
      financialHighlights: '财务亮点',
      growthAnalysis: '成长性分析',
      cashflowAnalysis: '现金流分析',
      riskSignals: '风险提示',
      aiConclusion: 'AI 总结'
    }
    getResearchReport.mockResolvedValue(report)
    saveResearchReport.mockResolvedValue(undefined)
    getResearchReports.mockResolvedValue({
      records: [{ id: 1, stockCode: '600519', stockName: '贵州茅台', year: 2024 }],
      total: 1,
      page: 1,
      size: 10
    })
    getResearchReportSnapshot.mockResolvedValue({
      id: 1,
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      report
    })

    await store.generateReport('600519', 2024, '贵州茅台')
    await store.saveCurrentReport()
    store.updateReportFilter('keyword', '茅台')
    await store.fetchReports()
    await store.fetchReportDetail(1)

    expect(saveResearchReport).toHaveBeenCalledWith({
      stockCode: '600519',
      year: 2024,
      report
    })
    expect(store.reports[0].id).toBe(1)
    expect(store.selectedReport.report.aiConclusion).toBe('AI 总结')
    expect(getResearchReports).toHaveBeenCalledWith({ page: 1, size: 10, keyword: '茅台' })
  })

  it('exports saved markdown snapshots without requiring a live current report', () => {
    store.exportMarkdown(null, {
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      reportMarkdown: '# 保存快照'
    })

    expect(URL.createObjectURL).toHaveBeenCalledTimes(1)
    expect(clickSpy).toHaveBeenCalledTimes(1)
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:report')
  })
})
