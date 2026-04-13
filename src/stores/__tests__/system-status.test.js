import { beforeEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useSystemStatusStore } from '../system-status.js'

vi.mock('@/api/system.js', () => ({
  getSystemSyncStatus: vi.fn()
}))

import { getSystemSyncStatus } from '@/api/system.js'

describe('system status store', () => {
  let store

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    store = useSystemStatusStore()
  })

  it('loads a frontend sync status DTO and caches it until forced', async () => {
    getSystemSyncStatus.mockResolvedValue({
      dataSource: 'akshare',
      syncStatus: {
        warmup: { state: 'SUCCESS', summary: 'ok' }
      },
      recentLogs: [{ taskName: 'warmup', state: 'SUCCESS' }]
    })

    await store.fetchStatus()
    await store.fetchStatus()
    await store.fetchStatus(true)

    expect(getSystemSyncStatus).toHaveBeenCalledTimes(2)
    expect(store.tasks[0]).toMatchObject({ key: 'warmup', state: 'SUCCESS' })
    expect(store.recentLogs[0].taskName).toBe('warmup')
  })

  it('surfaces API errors without discarding the previous snapshot', async () => {
    store.snapshot = { dataSource: 'akshare' }
    getSystemSyncStatus.mockRejectedValue(new Error('unauthorized'))

    await expect(store.fetchStatus(true)).rejects.toThrow('unauthorized')

    expect(store.snapshot.dataSource).toBe('akshare')
    expect(store.error).toBe('unauthorized')
  })
})
