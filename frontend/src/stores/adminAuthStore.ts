import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { API_ENDPOINTS, STORAGE_KEYS } from '@/constants/uiConstants'
import type { AdminProfileResponse, LoginResponse } from '@/types/api'
import { httpRequest } from '@/utils/http'

/**
 * 管理后台会话与首次登录强制改密状态仓库（Pinia Composition Setup 风格）。
 */
export const useAdminAuthStore = defineStore('adminAuth', () => {
  const token = ref<string>(localStorage.getItem(STORAGE_KEYS.ADMIN_TOKEN) || '')
  const username = ref<string>(localStorage.getItem(STORAGE_KEYS.ADMIN_USERNAME) || '')
  const mustChangePassword = ref<boolean>(false)
  const profileLoaded = ref<boolean>(false)

  const isAuthenticated = computed(() => Boolean(token.value))

  function applyLoginSession(resp: LoginResponse) {
    token.value = resp.token
    username.value = resp.username
    mustChangePassword.value = resp.mustChangePassword
    profileLoaded.value = true
    localStorage.setItem(STORAGE_KEYS.ADMIN_TOKEN, resp.token)
    localStorage.setItem(STORAGE_KEYS.ADMIN_USERNAME, resp.username)
  }

  async function login(account: string, password: string): Promise<LoginResponse> {
    const resp = await httpRequest<LoginResponse>(API_ENDPOINTS.ADMIN_LOGIN, {
      method: 'POST',
      body: JSON.stringify({ username: account, password })
    })
    applyLoginSession(resp)
    return resp
  }

  async function refreshProfile(): Promise<void> {
    if (!token.value) {
      return
    }
    try {
      const profile = await httpRequest<AdminProfileResponse>(API_ENDPOINTS.ADMIN_ME)
      username.value = profile.username
      mustChangePassword.value = profile.mustChangePassword
      profileLoaded.value = true
    } catch {
      logout()
    }
  }

  async function changePassword(oldPassword: string, newPassword: string): Promise<void> {
    const resp = await httpRequest<LoginResponse>(API_ENDPOINTS.ADMIN_CHANGE_PASSWORD, {
      method: 'POST',
      body: JSON.stringify({ oldPassword, newPassword })
    })
    applyLoginSession(resp)
  }

  function logout() {
    token.value = ''
    username.value = ''
    mustChangePassword.value = false
    profileLoaded.value = false
    localStorage.removeItem(STORAGE_KEYS.ADMIN_TOKEN)
    localStorage.removeItem(STORAGE_KEYS.ADMIN_USERNAME)
  }

  return {
    token,
    username,
    mustChangePassword,
    profileLoaded,
    isAuthenticated,
    login,
    refreshProfile,
    changePassword,
    logout
  }
})
