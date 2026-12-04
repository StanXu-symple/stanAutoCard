import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

/**
 * Vite 双目标物理隔离构建与开发配置。
 * - VITE_APP_TARGET=portal：仅打包门户与卡密代充页面至 dist/portal（挂载于 8080 端口）
 * - VITE_APP_TARGET=admin ：仅打包管理后台页面至 dist/admin（挂载于 8081 端口）
 */
export default defineConfig(() => {
  const isAdminTarget = process.env.VITE_APP_TARGET === 'admin'
  const entryPath = isAdminTarget ? './src/entries/adminEntry.ts' : './src/entries/portalEntry.ts'
  const outDir = isAdminTarget ? 'dist/admin' : 'dist/portal'

  return {
    plugins: [vue()],
    resolve: {
      alias: {
        '@': fileURLToPath(new URL('./src', import.meta.url)),
        '@app-entry': fileURLToPath(new URL(entryPath, import.meta.url))
      }
    },
    css: {
      postcss: {}
    },
    server: {
      port: isAdminTarget ? 5174 : 5173,
      proxy: {
        '/api': {
          target: 'http://127.0.0.1:18080',
          changeOrigin: true
        }
      }
    },
    build: {
      outDir,
      emptyOutDir: true,
      sourcemap: false
    }
  }
})
