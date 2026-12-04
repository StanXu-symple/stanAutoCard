import { ROUTE_PATHS, STORAGE_KEYS } from '@/constants/uiConstants'
import type { ApiResponse } from '@/types/api'

/**
 * 统一轻量级 Fetch HTTP 客户端封装。
 * 自动为 /api/admin 请求附加管理员 Bearer 令牌，并统一解析业务异常消息。
 */
export async function httpRequest<T>(
  url: string,
  options: RequestInit = {}
): Promise<T> {
  const headers = new Headers(options.headers || {})
  if (!headers.has('Content-Type') && options.body && typeof options.body === 'string') {
    headers.set('Content-Type', 'application/json;charset=UTF-8')
  }

  if (url.startsWith('/api/admin')) {
    const token = localStorage.getItem(STORAGE_KEYS.ADMIN_TOKEN)
    if (token) {
      headers.set('Authorization', `Bearer ${token}`)
    }
  }

  const response = await fetch(url, {
    ...options,
    headers
  })

  if (response.status === 401 && url.startsWith('/api/admin') && !url.endsWith('/auth/login')) {
    localStorage.removeItem(STORAGE_KEYS.ADMIN_TOKEN)
    if (window.location.pathname !== ROUTE_PATHS.ADMIN_LOGIN) {
      window.location.href = ROUTE_PATHS.ADMIN_LOGIN
    }
  }

  const payload = (await response.json().catch(() => null)) as ApiResponse<T> | null
  if (!response.ok || !payload || payload.code !== 0) {
    const errMsg = payload?.message || `请求失败（HTTP ${response.status}）`
    throw new Error(errMsg)
  }
  return payload.data
}

/**
 * 下载管理后台纯文本导出文件（携带管理员认证头）。
 */
export async function downloadAdminTextFile(url: string, fallbackFilename: string): Promise<void> {
  const token = localStorage.getItem(STORAGE_KEYS.ADMIN_TOKEN)
  const response = await fetch(url, {
    headers: token ? { Authorization: `Bearer ${token}` } : {}
  })
  if (!response.ok) {
    throw new Error(`导出文件失败（HTTP ${response.status}）`)
  }
  const blob = await response.blob()
  const objectUrl = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = objectUrl
  link.download = fallbackFilename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(objectUrl)
}
