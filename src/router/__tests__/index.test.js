import { beforeEach, describe, expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { createPinia, setActivePinia } from 'pinia'
import { routes } from '../index.js'
import { useUserStore } from '../../stores/user.js'

function createTestRouter() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes
  })

  router.beforeEach((to) => {
    const userStore = useUserStore()
    if (to.meta.requiresAuth && !userStore.isLoggedIn) {
      return '/login'
    }
    if (to.name === 'Login' && userStore.isLoggedIn) {
      return '/'
    }
  })

  return router
}

describe('router guards', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('redirects unauthenticated users away from protected pages', async () => {
    const userStore = useUserStore()
    userStore.isLoggedIn = false
    const router = createTestRouter()

    await router.push('/user')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/login')
  })

  it('redirects authenticated users away from login', async () => {
    const userStore = useUserStore()
    userStore.isLoggedIn = true
    const router = createTestRouter()

    await router.push('/login')
    await router.isReady()

    expect(router.currentRoute.value.path).toBe('/')
  })
})