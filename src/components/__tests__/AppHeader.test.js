import { createMemoryHistory, createRouter } from 'vue-router'
import { mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { describe, expect, it, vi } from 'vitest'
import AppHeader from '../AppHeader.vue'

function createTestRouter() {
  return createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div>Home</div>' } },
      { path: '/stock/:code', component: { template: '<div>Stock</div>' } },
      { path: '/user', component: { template: '<div>User</div>' } },
      { path: '/search', component: { template: '<div>Search</div>' } },
      { path: '/compare', component: { template: '<div>Compare</div>' } },
      { path: '/login', component: { template: '<div>Login</div>' } }
    ]
  })
}

describe('AppHeader', () => {
  async function mountHeader() {
    const pinia = createPinia()
    setActivePinia(pinia)
    const router = createTestRouter()
    await router.push('/')
    await router.isReady()

    const wrapper = mount(AppHeader, {
      global: {
        plugins: [pinia, router]
      }
    })

    return { wrapper, router }
  }

  it('navigates to detail page for an exact stock code', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('600519')
    await wrapper.find('.search-form').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/stock/600519')
  })

  it('navigates to search page for a keyword', async () => {
    const { wrapper, router } = await mountHeader()
    const pushSpy = vi.spyOn(router, 'push')

    await wrapper.find('.search-input').setValue('茅台')
    await wrapper.find('.search-form').trigger('submit')

    expect(pushSpy).toHaveBeenCalledWith('/search?q=%E8%8C%85%E5%8F%B0')
  })
})
