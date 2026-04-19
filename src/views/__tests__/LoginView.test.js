import { describe, it, expect, vi, beforeEach } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import fc from 'fast-check'
import LoginView from '../LoginView.vue'

// Mock vue-router
const pushMock = vi.fn()
vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: pushMock
  })
}))

// Mock auth API - track calls to login
const loginMock = vi.fn()
const registerMock = vi.fn()
vi.mock('@/api/auth.js', () => ({
  login: (...args) => loginMock(...args),
  register: (...args) => registerMock(...args),
  getUserInfo: vi.fn()
}))

// Mock user store login to track if API was called
const storeLoginMock = vi.fn()
vi.mock('@/stores/user.js', async () => {
  const { defineStore } = await import('pinia')
  return {
    useUserStore: defineStore('user', {
      state: () => ({
        isLoggedIn: false,
        userInfo: null,
        token: null,
        favorites: [],
        history: []
      }),
      actions: {
        async login(username, password) {
          return storeLoginMock(username, password)
        },
        logout() {
          this.token = null
          this.isLoggedIn = false
        }
      }
    })
  }
})

function mountLoginView() {
  return mount(LoginView, {
    global: {
      plugins: [createPinia()],
      stubs: {
        GeometricCharacter: { template: '<div class="geo-stub"></div>' }
      }
    }
  })
}

describe('LoginView Property Tests', () => {
  beforeEach(() => {
    pushMock.mockReset()
    loginMock.mockReset()
    registerMock.mockReset()
    storeLoginMock.mockReset()
    setActivePinia(createPinia())
  })

  /**
   * Feature: login-compare-search-backend, Property 2: 登录表单空值校验
   * Validates: Requirements 2.6
   *
   * 对于任意由纯空白字符组成的字符串（包括空字符串、空格、制表符等）作为用户名或密码，
   * 提交登录表单时应被拒绝，表单不应发起 API 请求，且应显示校验错误信息。
   */
  it('Property 2: whitespace-only username or password should be rejected on submit', async () => {
    const whitespaceArb = fc.stringOf(fc.constantFrom(' ', '\t', '\n', ''))

    await fc.assert(
      fc.asyncProperty(
        whitespaceArb,
        whitespaceArb,
        fc.boolean(),
        async (wsUsername, wsPassword, usernameIsWhitespace) => {
          // At least one of username/password must be whitespace-only
          // We test: either username is whitespace (with valid password) or password is whitespace (with valid username) or both
          const username = usernameIsWhitespace ? wsUsername : 'validuser'
          const password = usernameIsWhitespace ? 'validpass' : wsPassword

          // Skip if both happen to be non-empty after trim (only when usernameIsWhitespace is false and wsPassword has content)
          if (username.trim() !== '' && password.trim() !== '') return

          storeLoginMock.mockClear()

          const wrapper = mountLoginView()

          const inputs = wrapper.findAll('.form-input')
          await inputs[0].setValue(username)
          await inputs[1].setValue(password)

          await wrapper.find('form').trigger('submit')
          await wrapper.vm.$nextTick()

          // Should show error message
          const errorEl = wrapper.find('.error-message')
          expect(errorEl.exists()).toBe(true)
          expect(errorEl.text().length).toBeGreaterThan(0)

          // Should NOT have called the store login (no API request)
          expect(storeLoginMock).not.toHaveBeenCalled()

          wrapper.unmount()
        }
      ),
      { numRuns: 100 }
    )
  })

  /**
   * Feature: login-compare-search-backend, Property 3: 密码可见性切换
   * Validates: Requirements 2.3
   *
   * 对于任意初始密码可见性状态（明文或密文），点击眼睛图标按钮一次应翻转可见性状态，
   * 再点击一次应恢复到初始状态。
   */
  it('Property 3: toggling password visibility twice should restore original state', async () => {
    await fc.assert(
      fc.asyncProperty(
        fc.boolean(),
        async (initialVisible) => {
          const wrapper = mountLoginView()

          // Set initial showPassword state via the component's internal ref
          // We do this by clicking the toggle button if we want it to start as visible
          const passwordInput = wrapper.findAll('.form-input')[1]
          const toggleBtn = wrapper.find('.toggle-password')

          // Default state is showPassword = false (type="password")
          // If initialVisible is true, click once to set it to visible first
          if (initialVisible) {
            await toggleBtn.trigger('click')
            await wrapper.vm.$nextTick()
          }

          // Record the initial type
          const initialType = passwordInput.attributes('type')
          const expectedInitialType = initialVisible ? 'text' : 'password'
          expect(initialType).toBe(expectedInitialType)

          // Click once: should flip
          await toggleBtn.trigger('click')
          await wrapper.vm.$nextTick()
          const afterFirstClick = passwordInput.attributes('type')
          const expectedFlipped = initialVisible ? 'password' : 'text'
          expect(afterFirstClick).toBe(expectedFlipped)

          // Click again: should restore
          await toggleBtn.trigger('click')
          await wrapper.vm.$nextTick()
          const afterSecondClick = passwordInput.attributes('type')
          expect(afterSecondClick).toBe(expectedInitialType)

          wrapper.unmount()
        }
      ),
      { numRuns: 100 }
    )
  })

  it('uses the primary submit button style and disables it while submitting', async () => {
    let resolveLogin
    storeLoginMock.mockReturnValue(new Promise((resolve) => {
      resolveLogin = resolve
    }))

    const wrapper = mountLoginView()
    const inputs = wrapper.findAll('.form-input')
    const submitButton = wrapper.find('.submit-btn')

    expect(submitButton.classes()).toContain('primary-btn')

    await inputs[0].setValue('alice')
    await inputs[1].setValue('password123')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('.submit-btn').attributes('disabled')).toBeDefined()

    resolveLogin({ token: 'dev-mock-token:alice', devFallback: true })
    await flushPromises()

    expect(pushMock).toHaveBeenCalledWith('/')
    wrapper.unmount()
  })

  it('completes login and navigates home when the store resolves through dev fallback', async () => {
    storeLoginMock.mockResolvedValue({ token: 'dev-mock-token:demo', devFallback: true })

    const wrapper = mountLoginView()
    const inputs = wrapper.findAll('.form-input')

    await inputs[0].setValue('demo')
    await inputs[1].setValue('password123')
    await wrapper.find('form').trigger('submit')
    await flushPromises()

    expect(storeLoginMock).toHaveBeenCalledWith('demo', 'password123')
    expect(pushMock).toHaveBeenCalledWith('/')
    expect(wrapper.find('.error-message').exists()).toBe(false)

    wrapper.unmount()
  })
})
