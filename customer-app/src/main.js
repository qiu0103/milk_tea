import { createSSRApp } from 'vue'
import App from './App.vue'

/** 新建app。 */
export function createApp() {
  const app = createSSRApp(App)
  return { app }
}
