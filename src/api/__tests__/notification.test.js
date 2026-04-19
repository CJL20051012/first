import { beforeEach, describe, expect, it, vi } from 'vitest'
import apiClient from '../client.js'
import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationAsRead
} from '../notification.js'

vi.mock('../client.js', () => ({
  default: {
    get: vi.fn(),
    patch: vi.fn()
  }
}))

describe('notification api', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('requests notifications from the backend', async () => {
    const pageResult = {
      records: [{ id: 1, title: '通知' }],
      total: 1,
      page: 1,
      size: 10
    }
    apiClient.get.mockResolvedValue(pageResult)

    await expect(getNotifications({ page: 1, size: 10, unreadOnly: false })).resolves.toEqual(pageResult)
    expect(apiClient.get).toHaveBeenCalledWith('/notifications', {
      params: { page: 1, size: 10, unreadOnly: false }
    })
  })

  it('marks a notification as read', async () => {
    apiClient.patch.mockResolvedValue(undefined)

    await expect(markNotificationAsRead(9)).resolves.toBeUndefined()
    expect(apiClient.patch).toHaveBeenCalledWith('/notifications/9/read')
  })

  it('requests unread notification count', async () => {
    apiClient.get.mockResolvedValue(3)

    await expect(getUnreadNotificationCount()).resolves.toBe(3)
    expect(apiClient.get).toHaveBeenCalledWith('/notifications/unread-count')
  })
})
