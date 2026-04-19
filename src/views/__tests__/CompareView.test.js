import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import CompareView from '../CompareView.vue'

const createResearchDraftMock = vi.fn()
const updateResearchDraftMock = vi.fn()
const routerPushMock = vi.fn(() => Promise.resolve())

vi.mock('../../api/stock.js', () => ({
  getStockList: vi.fn()
}))

vi.mock('../../api/compare.js', () => ({
  getCompareData: vi.fn(),
  getRadarData: vi.fn(),
  getAICompareAnalysis: vi.fn(),
  getDetailedCompareReport: vi.fn()
}))

vi.mock('../../api/research.js', () => ({
  createResearchDraft: (...args) => createResearchDraftMock(...args),
  updateResearchDraft: (...args) => updateResearchDraftMock(...args)
}))

vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: routerPushMock
  })
}))

vi.mock('../../components/ChartWrapper.vue', () => ({
  default: {
    template: '<div class="chart-stub"></div>'
  }
}))

import { getStockList } from '../../api/stock.js'
import {
  getAICompareAnalysis,
  getCompareData,
  getDetailedCompareReport,
  getRadarData
} from '../../api/compare.js'

describe('CompareView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    getStockList.mockResolvedValue([
      { name: '贵州茅台', code: '600519' },
      { name: '五粮液', code: '000858' }
    ])
    getCompareData.mockResolvedValue({
      companyAData: {
        revenue: 1741.44,
        netProfit: 862.28,
        roe: 0.37,
        debtRatio: 0.19,
        yoyRevenue: 0.157,
        yoyNetProfit: 0.152
      },
      companyBData: {
        revenue: 891.75,
        netProfit: 318.53,
        roe: 0.239,
        debtRatio: 0.275,
        yoyRevenue: 0.071,
        yoyNetProfit: 0.053
      },
      benchmarkName: '白酒行业 Benchmark'
    })
    getRadarData.mockResolvedValue({
      dimensions: ['盈利能力', '成长能力', '资产质量', '现金流', '杠杆'],
      companyA: [95, 82, 88, 90, 76],
      companyB: [78, 86, 80, 74, 68]
    })
    getAICompareAnalysis.mockResolvedValue({
      content: '谁更强：贵州茅台。为什么：ROE 与利润质量更强。适合什么场景：适合偏稳健的消费龙头跟踪。',
      provider: 'template',
      source: 'template-fallback',
      fallback: true,
      generatedAt: '2026-04-19T03:31:20'
    })
    getDetailedCompareReport.mockResolvedValue({
      content: '## 一、执行摘要\n详细说明两家公司在收入规模、利润质量与杠杆结构上的差异。',
      provider: 'deepseek',
      source: 'deepseek',
      fallback: false,
      generatedAt: '2026-04-19T03:35:20'
    })
    createResearchDraftMock.mockResolvedValue({
      id: 28,
      title: '贵州茅台 vs 五粮液 2024 财务对比报告'
    })
    updateResearchDraftMock.mockResolvedValue({ success: true })
  })

  it('renders the compare workspace, AI source, and metric table', async () => {
    const wrapper = mount(CompareView, {
      global: {
        plugins: [createPinia()]
      }
    })

    await flushPromises()
    await flushPromises()

    expect(wrapper.text()).toContain('多维财务对比报告')
    expect(wrapper.text()).toContain('AI 对比总结')
    expect(wrapper.text()).toContain('财务指标详情')
    expect(wrapper.text()).toContain('结论参考')
    expect(wrapper.text()).toContain('模板回退')
    expect(wrapper.find('.chart-stub').exists()).toBe(true)
  })

  it('syncs a detailed compare draft and opens the quick-jump dialog', async () => {
    const wrapper = mount(CompareView, {
      global: {
        plugins: [createPinia()]
      }
    })

    await flushPromises()
    await flushPromises()

    const generateButton = wrapper.findAll('button').find((button) => button.text() === '生成对比')
    await generateButton.trigger('click')
    await flushPromises()

    expect(createResearchDraftMock).toHaveBeenCalledWith({
      title: '贵州茅台 vs 五粮液 2024 财务对比报告',
      stockCode: '',
      source: 'compare',
      content: expect.stringContaining('## 一、执行摘要')
    })
    expect(getDetailedCompareReport).toHaveBeenCalledWith('600519', '000858', 2024)
    expect(wrapper.text()).toContain('详细对比报告已生成')
    expect(wrapper.text()).toContain('查看详细报告')

    const openButton = wrapper.findAll('button').find((button) => button.text() === '查看详细报告')
    await openButton.trigger('click')

    expect(routerPushMock).toHaveBeenCalledWith({
      path: '/user',
      query: {
        draftId: '28',
        work: 'draft'
      }
    })
  })
})
