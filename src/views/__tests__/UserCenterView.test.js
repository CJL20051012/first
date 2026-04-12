import { beforeEach, describe, expect, it, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { reactive } from 'vue'
import UserCenterView from '../UserCenterView.vue'

const pushMock = vi.fn()
const refreshUserDataMock = vi.fn()
const removeFavoriteMock = vi.fn()

const userStoreState = reactive({
  userInfo: { name: 'Alice', registerDate: '2024-01-15' },
  favorites: [],
  history: [],
  favoritesLoading: false,
  historyLoading: false,
  userDataError: '',
  refreshUserData: refreshUserDataMock,
  removeFavorite: removeFavoriteMock
})

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: pushMock })
}))

vi.mock('../../stores/user.js', () => ({
  useUserStore: () => userStoreState
}))

describe('UserCenterView', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    userStoreState.favorites = [{ code: '600519', name: '贵州茅台', time: '2024-03-01' }]
    userStoreState.history = [{ code: '300750', name: '宁德时代', time: '2024-03-02', keyword: '新能源' }]
  })

  it('renders profile, favorites, and history', () => {
    const wrapper = mount(UserCenterView)
    expect(wrapper.text()).toContain('Alice')
    expect(wrapper.text()).toContain('贵州茅台')
    expect(wrapper.text()).toContain('宁德时代')
  })
})