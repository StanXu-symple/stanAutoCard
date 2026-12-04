import { bootstrapApp } from '@app-entry'
import './assets/styles/tokens.css'

/**
 * StanAutoCard Vue 3 统一构建挂载入口。
 * 编译期通过 VITE_APP_TARGET（portal / admin）按目标端口注入完全隔离的路由与页面树。
 */
bootstrapApp()
