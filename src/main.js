import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { MotionPlugin } from '@vueuse/motion'
import App from './App.vue'
import router from '@/router'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import { useUserStore } from '@/stores/user.js'
import { registerUnauthorizedHandler } from '@/services/auth-handler.js'
import { notifyInfo } from '@/utils/notify.js'
import 'element-plus/es/components/message/style/css'
import '@/styles/index.scss'
import '@/styles/tailwind.css'

function isExtensionUrl(value = '') {
  return (
    value.includes('chrome-extension://') ||
    value.includes('moz-extension://') ||
    value.includes('safari-extension://')
  )
}

function stringifyReason(reason) {
  if (!reason) {
    return ''
  }

  return [
    reason.message,
    reason.stack,
    typeof reason === 'string' ? reason : String(reason)
  ].filter(Boolean).join(' ')
}

function isExternalNoise(message = '', source = '') {
  const combined = `${message} ${source}`.toLowerCase()

  return (
    isExtensionUrl(source) ||
    combined.includes('daxuesoutijiang.com/api/log') ||
    combined.includes('www.daxuesoutijiang.com') ||
    combined.includes('a listener indicated an asynchronous response') ||
    combined.includes('message channel closed') ||
    combined.includes('extension context invalidated') ||
    (message.includes('is not a function') && /[$\w]\[w\]/.test(message))
  )
}

window.addEventListener('error', (event) => {
  const message = event.message || ''
  const source = event.filename || event.error?.stack || ''

  if (isExternalNoise(message, source)) {
    console.warn('Ignored external script error:', message)
    event.preventDefault()
  }
})

window.addEventListener('unhandledrejection', (event) => {
  const reason = stringifyReason(event.reason)

  if (isExternalNoise(reason)) {
    console.warn('Ignored extension error:', reason)
    event.preventDefault()
  }
})

const pinia = createPinia()
const app = createApp(App)

app.use(pinia)
app.use(router)
app.use(MotionPlugin)

const userStore = useUserStore(pinia)
userStore.initializeSession()

registerUnauthorizedHandler(async () => {
  userStore.logout()
  if (router.currentRoute.value.name !== 'Login') {
    await router.push('/login')
  }
  notifyInfo(AUTH_COPY.sessionExpired)
})

app.mount('#app')
