import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import DetailView from '../DetailView.vue'
import { useResearchReportStore } from '@/stores/research-report.js'
import { useStockStore } from '@/stores/stock.js'
import { useUserStore } from '@/stores/user.js'

const routeMock = { params: { code: '600519' } }
const pushMock = vi.fn()
const notifyInfoMock = vi.hoisted(() => vi.fn())
const notifyErrorMock = vi.hoisted(() => vi.fn())
const notifySuccessMock = vi.hoisted(() => vi.fn())

vi.mock('vue-router', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    useRoute: () => routeMock,
    useRouter: () => ({ push: pushMock })
  }
})

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: (...args) => notifyInfoMock(...args),
  notifyError: (...args) => notifyErrorMock(...args),
  notifySuccess: (...args) => notifySuccessMock(...args)
}))

vi.mock('../../api/stock.js', () => ({
  getStockDetail: vi.fn(),
  getFinancialTrend: vi.fn(),
  getStockList: vi.fn(),
  getAIInterpretation: vi.fn()
}))

vi.mock('@/api/user.js', () => ({
  addFavorite: vi.fn(),
  getFavorites: vi.fn(),
  getHistory: vi.fn(),
  getResearchNote: vi.fn(),
  removeFavorite: vi.fn(),
  saveResearchNote: vi.fn()
}))

vi.mock('../../components/ChartWrapper.vue', () => ({
  default: {
    props: ['option', 'height'],
    template: '<div class="chart-stub"></div>'
  }
}))

import { getAIInterpretation, getFinancialTrend, getStockDetail } from '../../api/stock.js'
import { getFavorites, getResearchNote, saveResearchNote } from '@/api/user.js'

function mountDetail({ loggedIn = false } = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const userStore = useUserStore()
  userStore.isLoggedIn = loggedIn
  userStore.token = loggedIn ? 'test-token' : null

  const wrapper = mount(DetailView, {
    global: {
      plugins: [pinia]
    }
  })

  return {
    wrapper,
    reportStore: useResearchReportStore(),
    stockStore: useStockStore(),
    userStore
  }
}

describe('DetailView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    routeMock.params.code = '600519'
    getStockDetail.mockResolvedValue({
      code: '600519',
      name: '贵州茅台',
      price: 1684,
      pe: 28.45,
      pb: 8.12,
      marketCap: '2.11万亿'
    })
    getFinancialTrend.mockResolvedValue([{ year: 2024, revenue: 1505, netProfit: 747 }])
    getAIInterpretation.mockResolvedValue({
      content: 'Quick AI summary',
      provider: 'deepseek',
      source: 'deepseek',
      fallback: false,
      generatedAt: '2026-04-17T12:00:00'
    })
    getFavorites.mockResolvedValue({ records: [], total: 0, page: 1, size: 20 })
    getResearchNote.mockResolvedValue({
      stockCode: '600519',
      tags: '白酒,现金流',
      note: '关注现金流质量',
      researchStatus: 'researching'
    })
    saveResearchNote.mockResolvedValue({})
  })

  it('loads and renders the stock detail dashboard', async () => {
    const { wrapper } = mountDetail()
    await flushPromises()

    expect(getStockDetail).toHaveBeenCalledWith('600519')
    expect(getFinancialTrend).toHaveBeenCalledWith('600519')
    expect(getAIInterpretation).toHaveBeenCalledWith('600519', 2024)
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('AI 智能分析')
    expect(wrapper.text()).toContain('核心指标')
    expect(wrapper.text()).toContain('AI 快速解读')
    expect(wrapper.text()).toContain('deepseek')
    expect(wrapper.text()).toContain('Quick AI summary')
    expect(wrapper.find('.chart-stub').exists()).toBe(true)
  })

  it('shows template fallback notice for quick AI interpretation', async () => {
    getAIInterpretation.mockResolvedValue({
      content: 'Template interpretation',
      provider: 'template',
      source: 'fallback',
      fallback: true,
      generatedAt: '2026-04-17T12:00:00'
    })

    const { wrapper } = mountDetail()
    await flushPromises()

    expect(wrapper.text()).toContain('Template interpretation')
    expect(wrapper.text()).toContain('当前为模板生成内容，非 AI 实时分析')
  })

  it('reloads quick AI interpretation when selected year changes', async () => {
    const { stockStore } = mountDetail()
    await flushPromises()
    getAIInterpretation.mockClear()

    stockStore.setYear(2023)
    await flushPromises()

    expect(getAIInterpretation).toHaveBeenCalledWith('600519', 2023)
  })

  it('shows saved snapshot actions for the current stock and year', async () => {
    const { wrapper, reportStore } = mountDetail()
    reportStore.reports = [
      {
        id: 9,
        stockCode: '600519',
        stockName: '贵州茅台',
        year: 2024,
        title: '贵州茅台（600519）2024 年研究报告',
        summary: '已保存的摘要',
        createTime: '2024-05-22T10:20:00',
        reportMarkdown: '# 已保存快照'
      }
    ]
    await flushPromises()

    expect(wrapper.text()).toContain('查看快照')
    expect(wrapper.text()).toContain('更新报告')
    expect(wrapper.text()).toContain('导出已保存快照')
    expect(wrapper.text()).toContain('已保存的摘要')

    const viewButton = wrapper.findAll('button').find((button) => button.text().includes('查看快照'))
    await viewButton.trigger('click')

    expect(pushMock).toHaveBeenCalledWith('/reports')
  })

  it('routes unauthenticated favorite attempts to login', async () => {
    const { wrapper } = mountDetail()
    await flushPromises()

    await wrapper.find('.star').trigger('click')

    expect(pushMock).toHaveBeenCalledWith('/login')
    expect(notifyInfoMock).toHaveBeenCalled()
  })

  it('loads and saves research note for logged-in users', async () => {
    const { wrapper } = mountDetail({ loggedIn: true })
    await flushPromises()

    expect(getResearchNote).toHaveBeenCalledWith('600519')
    expect(wrapper.text()).toContain('我的研究笔记')

    await wrapper.find('.note-editor__header').trigger('click')
    await flushPromises()

    const select = wrapper.find('.note-editor select')
    const input = wrapper.find('.note-editor input[type="text"]')
    const textarea = wrapper.find('.note-editor textarea')
    expect(select.element.value).toBe('researching')
    expect(input.element.value).toBe('白酒,现金流')
    expect(textarea.element.value).toBe('关注现金流质量')

    await select.setValue('holding')
    await input.setValue('白酒,长期')
    await textarea.setValue('复查渠道库存')
    await wrapper.find('.note-editor .btn-primary').trigger('click')
    await flushPromises()

    expect(saveResearchNote).toHaveBeenCalledWith({
      stockCode: '600519',
      tags: '白酒,长期',
      note: '复查渠道库存',
      researchStatus: 'holding'
    })
    expect(notifySuccessMock).toHaveBeenCalledWith('研究笔记已保存')
  })

  it('falls back to an empty editable note when no saved note exists', async () => {
    getResearchNote.mockRejectedValueOnce(new Error('not found'))

    const { wrapper } = mountDetail({ loggedIn: true })
    await flushPromises()

    await wrapper.find('.note-editor__header').trigger('click')
    await flushPromises()

    expect(wrapper.find('.note-editor select').element.value).toBe('watching')
    expect(wrapper.find('.note-editor input[type="text"]').element.value).toBe('')
    expect(wrapper.find('.note-editor textarea').element.value).toBe('')
  })
})
