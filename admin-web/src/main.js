import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import App from './App.vue'
import router from './router'
import { setupApiAuth } from './api/client'
import { useAuthStore } from './stores/auth'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn })

setupApiAuth(() => {
  const auth = useAuthStore()
  auth.logout()
  router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
})

app.mount('#app')
