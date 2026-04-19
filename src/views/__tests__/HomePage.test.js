import { mount } from '@vue/test-utils'
import { describe, expect, it, vi } from 'vitest'
import HomePage from '../HomePage.vue'

vi.mock('@/components/home/Navbar.vue', () => ({
  default: {
    name: 'Navbar',
    template: '<nav data-test="home-navbar">legacy navbar</nav>'
  }
}))

const stubs = {
  MarketStrip: { name: 'MarketStrip', template: '<div data-test="market-strip" />' },
  Hero: { name: 'Hero', template: '<div data-test="hero" />' },
  Shortcuts: { name: 'Shortcuts', template: '<div data-test="shortcuts" />' },
  ResearchReports: { name: 'ResearchReports', template: '<div data-test="research-reports" />' },
  BentoGrid: { name: 'BentoGrid', template: '<div data-test="bento-grid" />' },
  Sidebar: { name: 'Sidebar', template: '<aside data-test="home-sidebar" />' },
  Footer: { name: 'Footer', template: '<footer data-test="home-footer" />' },
  MobileNav: { name: 'MobileNav', template: '<nav data-test="mobile-nav" />' }
}

describe('HomePage', () => {
  it('uses the global AppHeader instead of the legacy home navbar', () => {
    const wrapper = mount(HomePage, {
      global: {
        stubs
      }
    })

    expect(wrapper.find('[data-test="home-navbar"]').exists()).toBe(false)
    expect(wrapper.find('[data-test="market-strip"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="hero"]').exists()).toBe(true)
    expect(wrapper.find('[data-test="mobile-nav"]').exists()).toBe(true)
  })

  it('does not keep the old top offset for a second header', () => {
    const wrapper = mount(HomePage, {
      global: {
        stubs
      }
    })

    expect(wrapper.find('.mt-16').exists()).toBe(false)
  })
})
