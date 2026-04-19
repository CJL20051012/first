import { defineStore } from 'pinia'
import {
  getNotifications,
  getUnreadNotificationCount,
  markNotificationAsRead
} from '@/api/notification.js'
import { useUserStore } from '@/stores/user.js'

function normalizePageResult(pageResult, fallbackPage = 1, fallbackSize = 10) {
  return {
    records: Array.isArray(pageResult?.records) ? pageResult.records : [],
    total: Number(pageResult?.total || 0),
    page: Number(pageResult?.page || fallbackPage),
    size: Number(pageResult?.size || fallbackSize)
  }
}

function normalizeNotification(item) {
  return {
    id: Number(item?.id || 0),
    type: item?.type || 'system',
    title: item?.title || '',
    content: item?.content || '',
    isRead: Boolean(item?.isRead),
    createTime: item?.createTime || ''
  }
}

export const useNotificationStore = defineStore('notification', {
  state: () => ({
    notifications: [],
    previewNotifications: [],
    unreadCount: 0,
    loading: false,
    previewLoading: false,
    listLoaded: false,
    unreadOnly: false,
    pagination: {
      total: 0,
      page: 1,
      size: 10
    }
  }),

  actions: {
    reset() {
      this.notifications = []
      this.previewNotifications = []
      this.unreadCount = 0
      this.loading = false
      this.previewLoading = false
      this.listLoaded = false
      this.unreadOnly = false
      this.pagination = {
        total: 0,
        page: 1,
        size: 10
      }
    },

    async fetchNotifications(options = {}) {
      const userStore = useUserStore()
      const {
        page = this.pagination.page,
        size = this.pagination.size,
        unreadOnly = false
      } = options

      if (!userStore.isLoggedIn) {
        this.reset()
        return []
      }

      this.loading = true

      try {
        const pageResult = normalizePageResult(await getNotifications({ page, size, unreadOnly }), page, size)
        this.notifications = pageResult.records.map(normalizeNotification)
        this.unreadOnly = Boolean(unreadOnly)
        this.pagination = {
          total: pageResult.total,
          page: pageResult.page,
          size: pageResult.size
        }
        this.listLoaded = true
        return this.notifications
      } finally {
        this.loading = false
      }
    },

    async fetchPreview(size = 10) {
      const userStore = useUserStore()

      if (!userStore.isLoggedIn) {
        this.previewNotifications = []
        this.previewLoading = false
        return []
      }

      this.previewLoading = true

      try {
        const pageResult = normalizePageResult(
          await getNotifications({ page: 1, size, unreadOnly: true }),
          1,
          size
        )
        this.previewNotifications = pageResult.records.map(normalizeNotification)
        return this.previewNotifications
      } finally {
        this.previewLoading = false
      }
    },

    async markAsRead(id) {
      const userStore = useUserStore()
      if (!userStore.isLoggedIn) {
        return
      }

      await markNotificationAsRead(id)
      this.syncMarkedAsReadLocally(id)
    },

    async fetchUnreadCount() {
      const userStore = useUserStore()
      if (!userStore.isLoggedIn) {
        this.unreadCount = 0
        return 0
      }

      this.unreadCount = Number(await getUnreadNotificationCount()) || 0
      return this.unreadCount
    },

    syncMarkedAsReadLocally(id) {
      const pageTarget = this.notifications.find((item) => item.id === id)
      const previewTarget = this.previewNotifications.find((item) => item.id === id)
      const wasUnread = [pageTarget, previewTarget].some((item) => item && !item.isRead)

      if (pageTarget) {
        pageTarget.isRead = true
      }

      if (previewTarget) {
        previewTarget.isRead = true
      }

      this.previewNotifications = this.previewNotifications.filter((item) => item.id !== id)

      if (wasUnread) {
        this.unreadCount = Math.max(0, this.unreadCount - 1)
      }

      if (this.unreadOnly) {
        const nextNotifications = this.notifications.filter((item) => item.id !== id)
        if (nextNotifications.length !== this.notifications.length) {
          this.notifications = nextNotifications
          this.pagination.total = Math.max(0, this.pagination.total - 1)
        }
      }
    }
  }
})
