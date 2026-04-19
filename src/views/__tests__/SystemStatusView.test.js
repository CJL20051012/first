import { beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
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
      dataSource: 'akshare',
      stockCount: 5312,
      financialReportCount: 4890,
      quoteSnapshotCount: 120402
    }
    systemStoreState.loading = false
    systemStoreState.error = ''
    systemStoreState.tasks = [
      {
        key: 'warmup',
        state: 'SUCCESS',
        summary: '预热完成',
        count: '42 份/分钟'
      }
    ]
    systemStoreState.recentLogs = []
  })

  it('renders the admin-only system status dashboard', async () => {
    const wrapper = mount(SystemStatusView, {
      global: { plugins: [createPinia()] }
    })
    await flushPromises()

    expect(fetchStatusMock).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('系统状态')
    expect(wrapper.text()).toContain('akshare')
    expect(wrapper.text()).toContain('启动预热')
    expect(wrapper.text()).toContain('预热完成')
    expect(wrapper.text()).toContain('数据完整度报告')
  })

  it('shows an error state when protected status loading fails', () => {
    systemStoreState.snapshot = null
    systemStoreState.error = '请先登录'

    const wrapper = mount(SystemStatusView, {
      global: { plugins: [createPinia()] }
    })

    expect(wrapper.text()).toContain('请先登录')
  })
})
