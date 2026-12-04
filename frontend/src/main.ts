import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import './assets/styles/tokens.css'

/**
 * StanAutoCard Vue 3 前端应用挂载入口。
 */
const app = createApp(App)
app.use(createPinia())
app.use(router)
app.mount('#app')
