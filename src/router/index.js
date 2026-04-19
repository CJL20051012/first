import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user.js'

const routes = [
  {
    path: '/',
    name: 'Home',
    component: () => import('@/views/HomePage.vue')
  },
  {
    path: '/old-home',
    name: 'OldHome',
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
    path: '/news',
    name: 'News',
    component: () => import('@/views/NewsCenterView.vue'),
    meta: { layout: 'app' }
  },
  {
    path: '/notifications',
    name: 'Notifications',
    component: () => import('@/views/NotificationsView.vue'),
    meta: { requiresAuth: true, layout: 'app' }
  },
  {
    path: '/admin/system',
    name: 'AdminSystem',
    component: () => import('@/views/SystemStatusView.vue'),
    meta: { requiresAuth: true, requiresAdmin: true, layout: 'app' }
  },
  {
    path: '/system',
    redirect: '/admin/system'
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
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()

  if (to.meta.requiresAuth && !userStore.isLoggedIn) {
    return '/login'
  }

  if (to.meta.requiresAdmin) {
    if (!userStore.userInfo && userStore.token) {
      await userStore.initializeSession()
    }

    if (!userStore.isAdmin) {
      return '/'
    }
  }

  if (to.name === 'Login' && userStore.isLoggedIn) {
    return '/'
  }
})

export default router
export { routes }
