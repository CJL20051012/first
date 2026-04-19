import { createMemoryHistory, createRouter } from 'vue-router'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { useUserStore } from '@/stores/user.js'
import AppHeader from '../AppHeader.vue'

const notifyInfoMock = vi.hoisted(() => vi.fn())

vi.mock('@/utils/notify.js', () => ({
  notifyInfo: (...args) => notifyInfoMock(...args)
}))

vi.mock('@/api/notification.js', () => ({
  getNotifications: vi.fn(),
  getUnreadNotificationCount: vi.fn(),
  markNotificationAsRead: vi.fn()
}))

vi.mock('@/api/user.js', () => ({
  getFavorites: vi.fn(),
  addFavorite: vi.fn(),
  removeFavorite: vi.fn(),
  getHistory: vi.fn(),
  getPreferences: vi.fn(),
  updatePreferences: vi.fn(),
  saveResearchNote: vi.fn()
}))

import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationAsRead
} from '@/api/notification.js'
import { getPreferences, updatePreferences } from '@/api/user.js'

let mountedWrapper = null

function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div>Home</div>' } },
      { path: '/stock/:code', component: { template: '<div>Stock</div>' } },
      { path: '/user', component: { template: '<div>User</div>' } },
      { path: '/reports', component: { template: '<div>Reports</div>' } },
      { path: '/admin/system', component: { template: '<div>System</div>' } },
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
    getNotifications.mockResolvedValue({
      records: [
        {
          id: 1,
          type: 'report_ready',
          title: '贵州茅台 研报已保存',
          content: '您的研报快照已成功保存',
          isRead: false,
          createTime: '2026-04-17T11:05:00'
        }
      ],
      total: 1,
      page: 1,
      size: 10
    })
    getUnreadNotificationCount.mockResolvedValue(2)
    markNotificationAsRead.mockResolvedValue(undefined)
    getPreferences.mockResolvedValue({
      compactMode: false,
      chartPreference: 'line',
      updateTime: '2026-04-17T11:05:00'
    })
    updatePreferences.mockResolvedValue(undefined)
  })

  afterEach(() => {
    mountedWrapper?.unmount()
    mountedWrapper = null
    document.body.innerHTML = ''
  })

  async function mountHeader(initialPath = '/') {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createTestRouter()
    await router.push(initialPath)
    await router.isReady()

    mountedWrapper = mount(AppHeader, {
      attachTo: document.body,
      global: {
        plugins: [pinia, router]
      }
    })

    return { wrapper: mountedWrapper, router }
  }

  it('routes exact stock codes to the detail page', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('600519')
    await wrapper.find('.search-box').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/stock/600519')
    expect(wrapper.find('.search-input').element.value).toBe('')
  })

  it('routes keywords to the search page', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('maotai')
    await wrapper.find('.search-box').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/search?q=maotai')
    expect(wrapper.find('.search-input').element.value).toBe('')
  })

  it('keeps only one top-right popover open at a time', async () => {
    const { wrapper } = await mountHeader()
    const [notificationButton, settingsButton] = wrapper.findAll('.icon-btn')

    await notificationButton.trigger('click')
    await flushPromises()
    expect(wrapper.find('.notification-popover').exists()).toBe(true)

    await settingsButton.trigger('click')
    expect(wrapper.find('.notification-popover').exists()).toBe(false)
    expect(wrapper.find('.header-popover').exists()).toBe(true)

    await wrapper.find('.account-trigger').trigger('click')
    expect(wrapper.find('.header-popover').exists()).toBe(false)
    expect(wrapper.find('.account-popover').exists()).toBe(true)
  })

  it('toggles the account popover by click instead of hover', async () => {
    const { wrapper } = await mountHeader()
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    await wrapper.vm.$nextTick()

    await wrapper.find('.account-trigger').trigger('click')
    expect(wrapper.find('.account-popover').exists()).toBe(true)

    await wrapper.find('.account-menu').trigger('mouseleave')
    expect(wrapper.find('.account-popover').exists()).toBe(true)

    await wrapper.find('.account-trigger').trigger('click')
    expect(wrapper.find('.account-popover').exists()).toBe(false)
  })

  it('loads notifications, shows unread badge, and marks items as read', async () => {
    const { wrapper } = await mountHeader()
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    await wrapper.vm.$nextTick()
    await flushPromises()

    expect(getUnreadNotificationCount).toHaveBeenCalled()
    expect(wrapper.find('.notification-badge').text()).toBe('2')

    await wrapper.findAll('.icon-btn')[0].trigger('click')
    await flushPromises()

    expect(getNotifications).toHaveBeenCalledWith({ page: 1, size: 10, unreadOnly: true })
    expect(wrapper.text()).toContain('贵州茅台 研报已保存')
    expect(wrapper.text()).toContain('仅展示未读消息')

    await wrapper.find('.notification-action').trigger('click')
    await flushPromises()

    expect(markNotificationAsRead).toHaveBeenCalledWith(1)
    expect(wrapper.find('.notification-badge').text()).toBe('1')
    expect(wrapper.text()).not.toContain('贵州茅台 研报已保存')
  })

  it('closes popovers on outside click and Escape', async () => {
    const { wrapper } = await mountHeader()

    await wrapper.find('.account-trigger').trigger('click')
    expect(wrapper.find('.account-popover').exists()).toBe(true)

    document.body.dispatchEvent(new MouseEvent('pointerdown', { bubbles: true }))
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.account-popover').exists()).toBe(false)

    await wrapper.findAll('.icon-btn')[0].trigger('click')
    expect(wrapper.find('.notification-popover').exists()).toBe(true)

    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))
    await wrapper.vm.$nextTick()
    expect(wrapper.find('.notification-popover').exists()).toBe(false)
  })

  it('loads and saves settings preferences from the backend', async () => {
    const { wrapper } = await mountHeader()
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    getPreferences
      .mockResolvedValueOnce({
        compactMode: false,
        chartPreference: 'line',
        updateTime: '2026-04-17T11:05:00'
      })
      .mockResolvedValueOnce({
        compactMode: true,
        chartPreference: 'line',
        updateTime: '2026-04-17T11:08:00'
      })
      .mockResolvedValueOnce({
        compactMode: true,
        chartPreference: 'bar',
        updateTime: '2026-04-17T11:10:00'
      })
    await wrapper.vm.$nextTick()

    await wrapper.findAll('.icon-btn')[1].trigger('click')
    await flushPromises()

    expect(getPreferences).toHaveBeenCalled()
    expect(wrapper.find('.settings-select').element.value).toBe('line')

    await wrapper.find('.settings-toggle').setValue(true)
    await flushPromises()

    expect(updatePreferences).toHaveBeenCalledWith({
      compactMode: true,
      chartPreference: 'line'
    })
    expect(notifyInfoMock).toHaveBeenCalledWith('已开启紧凑模式')

    await wrapper.find('.settings-select').setValue('bar')
    await flushPromises()

    expect(updatePreferences).toHaveBeenLastCalledWith({
      compactMode: true,
      chartPreference: 'bar'
    })
    expect(notifyInfoMock).toHaveBeenCalledWith('图表偏好已切换为柱状图')
  })

  it('shows login action when the user is not authenticated', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.account-trigger').trigger('click')
    expect(wrapper.text()).toContain('登录 / 注册')

    await wrapper.find('.login-btn').trigger('click')
    expect(pushSpy).toHaveBeenCalledWith('/login')
  })

  it('supports account switching and logout actions for authenticated users', async () => {
    const { wrapper, router } = await mountHeader('/user')
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    const pushSpy = vi.spyOn(router, 'push')
    await wrapper.vm.$nextTick()

    await wrapper.find('.account-trigger').trigger('click')
    await wrapper.find('.switch-account-btn').trigger('click')
    await flushPromises()

    expect(userStore.isLoggedIn).toBe(false)
    expect(pushSpy).toHaveBeenCalledWith('/login')
    expect(notifyInfoMock).toHaveBeenCalledWith('已退出当前账号，请登录其他账号')

    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    await wrapper.find('.account-trigger').trigger('click')
    await wrapper.find('.logout-btn').trigger('click')
    await flushPromises()

    expect(userStore.isLoggedIn).toBe(false)
    expect(pushSpy).toHaveBeenCalledWith('/')
    expect(notifyInfoMock).toHaveBeenCalledWith('已退出登录')
  })

  it('shows system status entry only for admins', async () => {
    const { wrapper } = await mountHeader()
    const userStore = useUserStore()

    userStore.isLoggedIn = true
    userStore.userInfo = { name: 'Alice', role: 'USER' }
    await wrapper.vm.$nextTick()
    expect(wrapper.text()).not.toContain('系统状态')

    userStore.userInfo = { name: 'Alice', role: 'ADMIN' }
    await wrapper.vm.$nextTick()
    expect(wrapper.text()).toContain('系统状态')
  })
})
