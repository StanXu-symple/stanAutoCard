/// <reference types="vite/client" />
// Vue 单文件组件模块类型声明（供 vue-tsc 编译期校验）
declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<Record<string, unknown>, Record<string, unknown>, unknown>
  export default component
}
