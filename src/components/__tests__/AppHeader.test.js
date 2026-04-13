import { createMemoryHistory, createRouter } from 'vue-router'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import { useUserStore } from '@/stores/user.js'
import AppHeader from '../AppHeader.vue'

const notifyInfoMock = vi.fn()

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: (...args) => notifyInfoMock(...args)
}))

function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div>Home</div>' } },
      { path: '/stock/:code', component: { template: '<div>Stock</div>' } },
      { path: '/user', component: { template: '<div>User</div>' } },
      { path: '/reports', component: { template: '<div>Reports</div>' } },
      { path: '/system', component: { template: '<div>System</div>' } },
      { path: '/screener', component: { template: '<div>Screener</div>' } },
      { path: '/search', component: { template: '<div>Search</div>' } },
      { path: '/compare', component: { template: '<div>Compare</div>' } },
      { path: '/login', component: { template: '<div>Login</div>' } }
    ]
  })
}

describe('AppHeader', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  async function mountHeader(initialPath = '/') {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createTestRouter()
    await router.push(initialPath)
    await router.isReady()

    const wrapper = mount(AppHeader, {
      global: {
        plugins: [pinia, router]
      }
    })

    return { wrapper, router }
  }

  it('navigates to detail page for an exact stock code', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('600519')
    await wrapper.find('.search-panel').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/stock/600519')
  })

  it('navigates to search page for a keyword', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('茅台')
    await wrapper.find('.search-panel').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/search?q=%E8%8C%85%E5%8F%B0')
  })

  it('switches account from the header actions', async () => {
    const { wrapper, router } = await mountHeader()
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice' }
    await wrapper.vm.$nextTick()

    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.account-menu').trigger('mouseenter')
    await wrapper.find('.switch-account-btn').trigger('click')
    await flushPromises()

    expect(userStore.isLoggedIn).toBe(false)
    expect(pushSpy).toHaveBeenCalledWith('/login')
    expect(notifyInfoMock).toHaveBeenNthCalledWith(1, '已退出当前账号，请登录其他账户')
  })

  it('logs out from protected pages back to the home page', async () => {
    const { wrapper, router } = await mountHeader('/user')
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice' }
    await wrapper.vm.$nextTick()

    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.account-menu').trigger('mouseenter')
    await wrapper.find('.logout-btn').trigger('click')
    await flushPromises()

    expect(userStore.isLoggedIn).toBe(false)
    expect(pushSpy).toHaveBeenCalledWith('/')
    expect(notifyInfoMock).toHaveBeenNthCalledWith(1, '已退出登录')
  })

  it('opens a compact account panel on hover and keeps personal center access', async () => {
    const { wrapper, router } = await mountHeader()
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice' }
    await wrapper.vm.$nextTick()

    const pushSpy = vi.spyOn(router, 'push')
    const trigger = wrapper.find('.account-trigger')

    expect(trigger.attributes('aria-expanded')).toBe('false')

    await wrapper.find('.account-menu').trigger('mouseenter')
    await wrapper.vm.$nextTick()

    expect(trigger.attributes('aria-expanded')).toBe('true')

    await wrapper.find('.profile-item').trigger('click')
    await flushPromises()

    expect(pushSpy).toHaveBeenCalledWith('/user')
  })
})
