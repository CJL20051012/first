import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from '@/router'
import { useUserStore } from '@/stores/user.js'
import { registerUnauthorizedHandler } from '@/services/auth-handler.js'
import { notifyInfo } from '@/utils/notify.js'
import '@/styles/index.scss'

const pinia = createPinia()
const app = createApp(App)

app.use(pinia)
app.use(ElementPlus)
app.use(router)

const userStore = useUserStore(pinia)
userStore.initializeSession()

registerUnauthorizedHandler(async () => {
  userStore.logout()
  if (router.currentRoute.value.name !== 'Login') {
    await router.push('/login')
  }
  notifyInfo('登录已失效，请重新登录')
})

app.mount('#app')
