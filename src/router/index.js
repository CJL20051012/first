import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user.js'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/HomeView.vue')
  },
  {
    path: '/stock/:code',
    name: 'Detail',
    component: () => import('@/views/DetailView.vue'),
    meta: { layout: 'app' }
  },
  {
    path: '/user',
    name: 'User',
    component: () => import('@/views/UserCenterView.vue'),
    meta: { requiresAuth: true, layout: 'app' }
  },
  {
    path: '/reports',
    name: 'Reports',
    component: () => import('@/views/ReportCenterView.vue'),
    meta: { requiresAuth: true, layout: 'app' }
  },
  {
    path: '/system',
    name: 'System',
    component: () => import('@/views/SystemStatusView.vue'),
    meta: { requiresAuth: true, layout: 'app' }
  },
  {
    path: '/screener',
    name: 'Screener',
    component: () => import('@/views/ScreenerView.vue'),
    meta: { layout: 'app' }
  },
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/LoginView.vue'),
    meta: { layout: 'blank' }
  },
  {
    path: '/compare',
    name: 'Compare',
    component: () => import('@/views/CompareView.vue'),
    meta: { layout: 'app' }
  },
  {
    path: '/search',
    name: 'Search',
    component: () => import('@/views/SearchResultsView.vue'),
    meta: { layout: 'app' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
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

export default router
export { routes }
