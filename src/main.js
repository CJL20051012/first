import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from '@/router'
import { AUTH_COPY } from '@/constants/auth-copy.js'
import { useUserStore } from '@/stores/user.js'
import { registerUnauthorizedHandler } from '@/services/auth-handler.js'
import { notifyInfo } from '@/utils/notify.js'
import 'element-plus/es/components/message/style/css'
import '@/styles/index.scss'

const pinia = createPinia()
const app = createApp(App)

app.use(pinia)
app.use(router)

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
