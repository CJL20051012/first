import { defineStore } from 'pinia'
import { getSystemSyncStatus } from '@/api/system.js'

export const useSystemStatusStore = defineStore('systemStatus', {
  state: () => ({
    snapshot: null,
    loading: false,
    error: '',
    loaded: false
  }),

  getters: {
    tasks: (state) => {
      const syncStatus = state.snapshot?.syncStatus || {}
      return Object.entries(syncStatus).map(([key, value]) => ({
        key,
        ...(value || {})
      }))
    },
    recentLogs: (state) => state.snapshot?.recentLogs || []
  },

  actions: {
    async fetchStatus(force = false) {
      if (this.loading || (this.loaded && !force)) {
        return this.snapshot
      }

      this.loading = true
      this.error = ''

      try {
        this.snapshot = await getSystemSyncStatus()
        this.loaded = true
        return this.snapshot
      } catch (error) {
        this.error = error?.message || '系统状态加载失败'
        throw error
      } finally {
        this.loading = false
      }
    }
  }
})
