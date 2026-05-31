import { createSSRApp } from 'vue'
import App from './App.vue'
import { formatDate, formatDateTime } from './utils/datetime'
const PUBLIC_PAGES = new Set([
  '/pages/login/login',
  '/pages/register/register'
])

function installAuthGuard() {
  const guard = {
    invoke(args) {
      const path = (args.url || '').split('?')[0]
      if (PUBLIC_PAGES.has(path)) return true
      if (!uni.getStorageSync('mt_token')) {
        uni.reLaunch({ url: '/pages/login/login' })
        return false
      }
      return true
    }
  }
  ;['navigateTo', 'redirectTo', 'reLaunch', 'switchTab'].forEach((name) => {
    uni.addInterceptor(name, guard)
  })
}

export function createApp() {
  installAuthGuard()
  const app = createSSRApp(App)
  app.config.globalProperties.formatDateTime = formatDateTime
  app.config.globalProperties.formatDate = formatDate
  return { app }}
