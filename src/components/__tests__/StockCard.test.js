import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import StockCard from '../StockCard.vue'

describe('StockCard', () => {
  it('renders name, formatted code, and positive change text', () => {
    const wrapper = mount(StockCard, {
      props: {
        name: '贵州茅台',
        code: '600519',
        change: 2.35
      }
    })

    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('600519.SH')
    expect(wrapper.text()).toContain('+2.35%')
  })

  it('renders negative change text', () => {
    const wrapper = mount(StockCard, {
      props: {
        name: '五粮液',
        code: '000858',
        change: -1.28
      }
    })

    expect(wrapper.text()).toContain('-1.28%')
  })
})
