import { ref } from 'vue'
import { defineStore } from 'pinia'
import { API_ENDPOINTS, STORAGE_KEYS } from '@/constants/uiConstants'
import type { PortalOverviewResponse } from '@/types/api'
import { httpRequest } from '@/utils/http'

/**
 * 公共门户全局配置与双语偏好状态仓库。
 */
export const usePortalStore = defineStore('portal', () => {
  const overview = ref<PortalOverviewResponse | null>(null)
  const loading = ref<boolean>(false)
  const locale = ref<'zh' | 'en'>(
    localStorage.getItem(STORAGE_KEYS.WORKBENCH_LOCALE) === 'en' ? 'en' : 'zh'
  )

  async function fetchOverview(force = false): Promise<PortalOverviewResponse | null> {
    if (overview.value && !force) {
      return overview.value
    }
    loading.value = true
    try {
      const data = await httpRequest<PortalOverviewResponse>(API_ENDPOINTS.PUBLIC_PORTAL)
      overview.value = data
      if (data.brandName) {
        document.title = `${data.brandName} · 自助代充门户`
      }
      return data
    } finally {
      loading.value = false
    }
  }

  function toggleLocale() {
    locale.value = locale.value === 'zh' ? 'en' : 'zh'
    localStorage.setItem(STORAGE_KEYS.WORKBENCH_LOCALE, locale.value)
  }

  return {
    overview,
    loading,
    locale,
    fetchOverview,
    toggleLocale
  }
})
