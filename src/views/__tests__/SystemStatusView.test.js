import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { reactive } from 'vue'
import SystemStatusView from '../SystemStatusView.vue'

const fetchStatusMock = vi.fn(() => Promise.resolve())

const systemStoreState = reactive({
  snapshot: null,
  loading: false,
  error: '',
  tasks: [],
  recentLogs: [],
  fetchStatus: fetchStatusMock
})

vi.mock('@/stores/system-status.js', () => ({
  useSystemStatusStore: () => systemStoreState
}))

describe('SystemStatusView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    systemStoreState.snapshot = {
      mode: 'mock',
      dataSource: 'akshare',
      stockCount: 5,
      financialReportCount: 12,
      quoteSnapshotCount: 8,
      watchlistSize: 4,
      dataCoverage: {
        financialReportsPerStock: 2.4,
        quoteSnapshotsPerStock: 1.6
      },
      latestSuccessfulSyncAt: '2024-01-01T09:00:10',
      latestFailureReason: '',
      dataQualityWarnings: ['核心财务字段完整']
    }
    systemStoreState.loading = false
    systemStoreState.error = ''
    systemStoreState.tasks = [
      {
        key: 'warmup',
        state: 'SUCCESS',
        summary: '预热完成',
        lastStartedAt: '2024-01-01T09:00:00',
        lastSucceededAt: '2024-01-01T09:00:10'
      }
    ]
    systemStoreState.recentLogs = [
      {
        taskName: 'warmup',
        state: 'SUCCESS',
        summary: '预热完成',
        createTime: '2024-01-01T09:00:10'
      }
    ]
  })

  it('renders the dedicated frontend sync status DTO', async () => {
    const wrapper = mount(SystemStatusView)
    await flushPromises()

    expect(fetchStatusMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('akshare')
    expect(wrapper.text()).toContain('股票基础信息')
    expect(wrapper.text()).toContain('启动预热')
    expect(wrapper.text()).toContain('预热完成')
  })

  it('shows an error state when protected status loading fails', () => {
    systemStoreState.snapshot = null
    systemStoreState.error = '请先登录'

    const wrapper = mount(SystemStatusView)

    expect(wrapper.text()).toContain('请先登录')
  })
})
