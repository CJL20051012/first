import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useResearchReportStore } from '../research-report.js'

vi.mock('@/api/research.js', () => ({
  getResearchReport: vi.fn(),
  getResearchReports: vi.fn(),
  getResearchReportSnapshot: vi.fn(),
  saveResearchReport: vi.fn()
}))

vi.mock('@/api/user.js', () => ({
  getResearchNote: vi.fn(),
  saveResearchNote: vi.fn()
}))

import {
  getResearchReport,
  getResearchReports,
  getResearchReportSnapshot,
  saveResearchReport
} from '@/api/research.js'
import { getResearchNote, saveResearchNote } from '@/api/user.js'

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
    getResearchNote.mockResolvedValue({
      stockCode: '600519',
      tags: '白酒',
      note: '关注现金流',
      researchStatus: 'validating'
    })
  })

  afterEach(() => {
    clickSpy.mockRestore()
  })

  it('generates, saves, lists, filters, and fetches report snapshots', async () => {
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
      records: [
        {
          id: 1,
          stockCode: '600519',
          stockName: '贵州茅台',
          year: 2024,
          summary: '报告摘要',
          createTime: '2024-05-22T10:20:00'
        }
      ],
      total: 1,
      page: 1,
      size: 10
    })
    getResearchReportSnapshot.mockResolvedValue({
      id: 1,
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      summary: '报告摘要',
      report,
      reportMarkdown: '# 保存快照'
    })

    await store.generateReport('600519', 2024, '贵州茅台')
    await store.saveCurrentReport()
    store.updateReportFilter('keyword', '茅台')
    store.updateReportFilter('year', '2024')
    await store.fetchReports()
    await store.fetchReportDetail(1)
    await Promise.resolve()

    expect(saveResearchReport).toHaveBeenCalledWith({
      stockCode: '600519',
      year: 2024,
      report
    })
    expect(getResearchReports).toHaveBeenCalledWith({
      page: 1,
      size: 10,
      keyword: '茅台',
      year: '2024',
      sort: 'created_desc'
    })
    expect(getResearchNote).toHaveBeenCalledWith('600519')
    expect(store.reports[0].title).toBe('贵州茅台（600519）2024 年研究报告')
    expect(store.selectedReport.report.aiConclusion).toBe('AI 总结')
    expect(store.researchNote.note).toBe('关注现金流')

    store.clearSelectedReport()
    expect(store.selectedReport).toBeNull()
    expect(store.researchNote.researchStatus).toBe('watching')
  })

  it('passes sort and recent filters to the backend query', async () => {
    getResearchReports.mockResolvedValue({
      records: [],
      total: 0,
      page: 2,
      size: 6
    })

    await store.fetchReports({
      page: 2,
      size: 6,
      keyword: '600519',
      year: 2024,
      sort: 'year_desc',
      recentOnly: true
    })

    expect(getResearchReports).toHaveBeenCalledWith({
      page: 2,
      size: 6,
      keyword: '600519',
      year: '2024',
      sort: 'year_desc',
      recentDays: 30
    })
    expect(store.filters.recentOnly).toBe(true)
    expect(store.pagination.page).toBe(2)
  })

  it('loads and saves observation note state', async () => {
    getResearchNote.mockResolvedValue({
      stockCode: '600519',
      tags: '白酒,现金流',
      note: '验证直营收入占比',
      researchStatus: 'validating'
    })
    saveResearchNote.mockResolvedValue({ success: true })

    await store.fetchResearchNote('600519')
    const saved = await store.saveResearchNote({
      stockCode: '600519',
      tags: '白酒',
      note: '持续跟踪',
      researchStatus: 'watching'
    })

    expect(store.researchNote.note).toBe('持续跟踪')
    expect(saved.researchStatus).toBe('watching')
    expect(saveResearchNote).toHaveBeenCalledWith({
      stockCode: '600519',
      tags: '白酒',
      note: '持续跟踪',
      researchStatus: 'watching',
      createTime: '',
      updateTime: ''
    })
  })

  it('exports saved markdown snapshots without requiring a live current report', () => {
    const content = store.exportMarkdown(null, {
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      reportMarkdown: '# 保存快照'
    })

    expect(content).toContain('# 保存快照')
    expect(URL.createObjectURL).toHaveBeenCalledTimes(1)
    expect(clickSpy).toHaveBeenCalledTimes(1)
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:report')
  })

  it('exports a current page summary and printable html with readable Chinese titles', () => {
    const listContent = store.exportReportList(
      [
        {
          id: 1,
          stockCode: '600519',
          stockName: '贵州茅台',
          year: 2024,
          summary: '报告摘要',
          createTime: '2024-05-22T10:20:00'
        }
      ],
      { page: 1, keyword: '茅台', year: '2024', recentOnly: true }
    )
    const html = store.exportPrintHtml(null, {
      stockCode: '600519',
      stockName: '贵州茅台',
      year: 2024,
      reportMarkdown: '# 保存快照'
    })

    expect(listContent).toContain('我的研报快照_2024_第1页')
    expect(listContent).toContain('范围：最近 30 天')
    expect(listContent).toContain('贵州茅台（600519）2024 年研究报告')
    expect(html).toContain('贵州茅台（600519）2024 年研究报告')
    expect(clickSpy).toHaveBeenCalledTimes(2)
  })

  it('captures detail loading failures', async () => {
    getResearchReportSnapshot.mockRejectedValue(new Error('详情不可用'))

    await expect(store.fetchReportDetail(9)).rejects.toThrow('详情不可用')

    expect(store.selectedReport).toBeNull()
    expect(store.detailError).toBe('详情不可用')
  })
})
