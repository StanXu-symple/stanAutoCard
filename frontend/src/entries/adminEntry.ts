import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from '@/App.vue'
import adminRouter from '@/router/adminRouter'

/**
 * 管理后台独立前端应用启动器（对应 dist/admin）。
 */
export function bootstrapApp(): void {
  const app = createApp(App)
  app.use(createPinia())
  app.use(adminRouter)
  app.mount('#app')
}
