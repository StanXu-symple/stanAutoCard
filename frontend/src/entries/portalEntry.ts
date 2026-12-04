import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from '@/App.vue'
import portalRouter from '@/router/portalRouter'

/**
 * 公共门户与自助代充独立前端应用启动器（对应 dist/portal）。
 */
export function bootstrapApp(): void {
  const app = createApp(App)
  app.use(createPinia())
  app.use(portalRouter)
  app.mount('#app')
}
