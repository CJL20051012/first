import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it } from 'vitest'
import { useUserStore } from '@/stores/user.js'
import WorkspaceSidebar from '../WorkspaceSidebar.vue'

function mountSidebar(options = {}) {
  const pinia = createPinia()
  setActivePinia(pinia)

  const wrapper = mount(WorkspaceSidebar, {
    global: {
      plugins: [pinia]
    },
    slots: options.slots
  })

  return { wrapper, userStore: useUserStore() }
}

describe('WorkspaceSidebar', () => {
  beforeEach(() => {
    localStorage.clear()
  })

  it('shows workspace summary instead of duplicated main navigation', () => {
    const { wrapper } = mountSidebar()

    expect(wrapper.text()).toContain('研究台概览')
    expect(wrapper.text()).toContain('登录后可见')
    expect(wrapper.text()).toContain('当前状态')
    expect(wrapper.findAll('a')).toHaveLength(0)
    expect(wrapper.text()).not.toContain('当前工作区')
    expect(wrapper.text()).not.toContain('顶部导航负责页面切换')
    expect(wrapper.text()).not.toContain('选股器')
    expect(wrapper.text()).not.toContain('研报中心')
    expect(wrapper.text()).not.toContain('系统状态')
  })

  it('renders page-specific slot content', () => {
    const { wrapper } = mountSidebar({
      slots: {
        default: '<section class="quota-card">本月额度 12 次</section>'
      }
    })

    expect(wrapper.find('.quota-card').exists()).toBe(true)
    expect(wrapper.text()).toContain('本月额度 12 次')
    expect(wrapper.text()).not.toContain('当前工作区')
  })

  it('uses the logged-in user summary when available', async () => {
    const { wrapper, userStore } = mountSidebar()

    userStore.isLoggedIn = true
    userStore.userInfo = { name: '王五', role: 'ADMIN' }
    await wrapper.vm.$nextTick()

    expect(wrapper.text()).toContain('王五')
    expect(wrapper.text()).toContain('管理员工作区')
    expect(wrapper.text()).toContain('你的收藏、历史和研报快照会在相关页面自动同步。')
  })
})
