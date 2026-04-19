import apiClient from './client.js'
import { canUseDevFallback, createDevPage } from './dev-fallback.js'

const fallbackNotifications = [
  {
    id: 1,
    type: 'report_ready',
    title: '宁德时代 研报已保存',
    content: '您的研报快照已成功保存',
    isRead: false,
    createTime: '2026-04-17T11:05:00'
  },
  {
    id: 2,
    type: 'sync_complete',
    title: '市场数据同步完成',
    content: '今日行情与财务数据已完成同步，可前往首页查看。',
    isRead: false,
    createTime: '2026-04-17T09:30:00'
  },
  {
    id: 3,
    type: 'system',
    title: '系统提示',
    content: '通知中心已接入真实接口，支持已读状态同步。',
    isRead: true,
    createTime: '2026-04-16T18:20:00'
  }
]

function filterNotifications(source, unreadOnly) {
  if (!Boolean(unreadOnly)) {
    return source
  }

  return source.filter((item) => !item.isRead)
}

export async function getNotifications(params = {}) {
  try {
    return await apiClient.get('/notifications', { params })
  } catch (error) {
    if (canUseDevFallback(error)) {
      return createDevPage(filterNotifications(fallbackNotifications, params.unreadOnly), params)
    }

    throw error
  }
}

export async function markNotificationAsRead(id) {
  try {
    return await apiClient.post(`/notifications/${id}/read`)
  } catch (error) {
    if (error?.response?.status === 404 || error?.response?.status === 405) {
      return apiClient.patch(`/notifications/${id}/read`)
    }

    if (canUseDevFallback(error)) {
      return { success: true, devFallback: true }
    }

    throw error
  }
}

export async function getUnreadNotificationCount() {
  try {
    return await apiClient.get('/notifications/unread-count')
  } catch (error) {
    if (canUseDevFallback(error)) {
      return fallbackNotifications.filter((item) => !item.isRead).length
    }

    throw error
  }
}
