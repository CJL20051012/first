import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useUserStore } from '@/stores/user.js'
import NotificationsView from '../NotificationsView.vue'

const notifyErrorMock = vi.hoisted(() => vi.fn())

vi.mock('@/utils/notify.js', () => ({
  notifyError: (...args) => notifyErrorMock(...args)
}))

vi.mock('@/api/notification.js', () => ({
  getNotifications: vi.fn(),
  getUnreadNotificationCount: vi.fn(),
  markNotificationAsRead: vi.fn()
}))

import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationAsRead
} from '@/api/notification.js'

function createRouterLinkStub() {
  return {
    props: ['to'],
    template: '<a :data-to="to"><slot /></a>'
  }
}

function mountView() {
  const pinia = createPinia()
  setActivePinia(pinia)

  const userStore = useUserStore()
  userStore.isLoggedIn = true
  userStore.userInfo = { name: 'Alice', role: 'USER' }

  return mount(NotificationsView, {
    global: {
      plugins: [pinia],
      stubs: {
        RouterLink: createRouterLinkStub()
      }
    }
  })
}

describe('NotificationsView', () => {
  beforeEach(() => {
    vi.clearAllMocks()

    getNotifications.mockResolvedValue({
      records: [
        {
          id: 1,
          type: 'report_ready',
          title: '宁德时代 2024 年研报已归档',
          content: '重点覆盖储能订单兑现和海外交付节奏。',
          isRead: false,
          createTime: '2026-04-18T11:30:00'
        }
      ],
      total: 1,
      page: 1,
      size: 10
    })
    getUnreadNotificationCount.mockResolvedValue(1)
    markNotificationAsRead.mockResolvedValue(undefined)
  })

  it('loads notification list and summary data on mount', async () => {
    const wrapper = mountView()
    await flushPromises()

    expect(getNotifications).toHaveBeenCalledWith({ page: 1, size: 10, unreadOnly: false })
    expect(getUnreadNotificationCount).toHaveBeenCalled()
    expect(wrapper.text()).toContain('通知中心')
    expect(wrapper.text()).toContain('宁德时代 2024 年研报已归档')
    expect(wrapper.text()).not.toContain('通知加载失败')
  })

  it('keeps the current list visible when mark-as-read fails', async () => {
    const error = new Error('Request failed with status code 403')
    error.response = { status: 403 }
    markNotificationAsRead.mockRejectedValue(error)

    const wrapper = mountView()
    await flushPromises()

    await wrapper.findAll('button').find((button) => button.text() === '标记已读').trigger('click')
    await flushPromises()

    expect(markNotificationAsRead).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('宁德时代 2024 年研报已归档')
    expect(wrapper.text()).not.toContain('通知加载失败')
    expect(notifyErrorMock).toHaveBeenCalledWith('当前通知操作被服务拒绝，请刷新页面后重试；如果刚切换过账号，请重新登录')
  })
})
