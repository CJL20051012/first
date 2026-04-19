import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useStockStore } from '@/stores/stock.js'
import AIPanel from '../AIPanel.vue'

describe('AIPanel', () => {
  function mountPanel(props = {}) {
    const pinia = createPinia()
    setActivePinia(pinia)
    const stockStore = useStockStore()
    stockStore.selectedYear = 2024
    stockStore.selectedTab = 'profitability'

    return mount(AIPanel, {
      props,
      global: {
        plugins: [pinia]
      }
    })
  }

  it('renders loading state', () => {
    const wrapper = mountPanel({ loading: true })
    expect(wrapper.find('[data-testid="ai-loading"]').exists()).toBe(true)
  })

  it('renders content and hint text', () => {
    const wrapper = mountPanel({
      content: 'AI 摘要',
      provider: 'deepseek',
      source: 'deepseek',
      generatedAt: '2026-04-13T21:30:00'
    })
    expect(wrapper.find('[data-testid="ai-content"]').text()).toContain('AI 摘要')
    expect(wrapper.text()).toContain('2024 年')
    expect(wrapper.text()).toContain('盈利能力')
    expect(wrapper.find('[data-testid="ai-meta"]').text()).toContain('DeepSeek 实时生成')
  })
})
