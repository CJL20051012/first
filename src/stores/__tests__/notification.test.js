import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useNotificationStore } from '../notification.js'
import { useUserStore } from '../user.js'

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

describe('notification store', () => {
  let notificationStore
  let userStore

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    notificationStore = useNotificationStore()
    userStore = useUserStore()
  })

  it('fetches notifications for logged-in users', async () => {
    userStore.isLoggedIn = true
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

    await notificationStore.fetchNotifications({ page: 1, size: 10 })

    expect(getNotifications).toHaveBeenCalledWith({ page: 1, size: 10, unreadOnly: false })
    expect(notificationStore.notifications[0]).toMatchObject({
      id: 1,
      title: '贵州茅台 研报已保存',
      isRead: false
    })
    expect(notificationStore.pagination.total).toBe(1)
  })

  it('marks notifications as read and updates unread count', async () => {
    userStore.isLoggedIn = true
    notificationStore.notifications = [
      {
        id: 5,
        type: 'report_ready',
        title: '宁德时代 研报已保存',
        content: '您的研报快照已成功保存',
        isRead: false,
        createTime: '2026-04-17T11:05:00'
      }
    ]
    notificationStore.previewNotifications = [
      {
        id: 5,
        type: 'report_ready',
        title: '宁德时代 研报已保存',
        content: '您的研报快照已成功保存',
        isRead: false,
        createTime: '2026-04-17T11:05:00'
      }
    ]
    notificationStore.unreadCount = 2
    markNotificationAsRead.mockResolvedValue(undefined)

    await notificationStore.markAsRead(5)

    expect(markNotificationAsRead).toHaveBeenCalledWith(5)
    expect(notificationStore.notifications[0].isRead).toBe(true)
    expect(notificationStore.previewNotifications).toHaveLength(0)
    expect(notificationStore.unreadCount).toBe(1)
  })

  it('fetches unread preview notifications for the header popover', async () => {
    userStore.isLoggedIn = true
    getNotifications.mockResolvedValue({
      records: [
        {
          id: 9,
          type: 'sync_complete',
          title: '自选股行情同步完成',
          content: '最新行情与估值字段已更新。',
          isRead: false,
          createTime: '2026-04-18T10:42:00'
        }
      ],
      total: 1,
      page: 1,
      size: 10
    })

    await notificationStore.fetchPreview(10)

    expect(getNotifications).toHaveBeenCalledWith({ page: 1, size: 10, unreadOnly: true })
    expect(notificationStore.previewNotifications).toHaveLength(1)
    expect(notificationStore.previewNotifications[0].title).toBe('自选股行情同步完成')
  })

  it('fetches unread count and resets when logged out', async () => {
    userStore.isLoggedIn = true
    getUnreadNotificationCount.mockResolvedValue(4)

    await expect(notificationStore.fetchUnreadCount()).resolves.toBe(4)
    expect(notificationStore.unreadCount).toBe(4)

    userStore.isLoggedIn = false
    await expect(notificationStore.fetchUnreadCount()).resolves.toBe(0)
    expect(notificationStore.unreadCount).toBe(0)
  })
})
