import { createRouter, createWebHistory } from 'vue-router'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import { useAdminAuthStore } from '@/stores/adminAuthStore'
import PortalHomeView from '@/views/PortalHomeView.vue'
import RechargeWorkbenchView from '@/views/RechargeWorkbenchView.vue'
import AdminLoginView from '@/views/admin/AdminLoginView.vue'
import AdminLayout from '@/views/admin/AdminLayout.vue'
import AdminDashboardView from '@/views/admin/AdminDashboardView.vue'
import AdminPlansView from '@/views/admin/AdminPlansView.vue'
import AdminCardsView from '@/views/admin/AdminCardsView.vue'
import AdminTasksView from '@/views/admin/AdminTasksView.vue'
import AdminAgentsView from '@/views/admin/AdminAgentsView.vue'
import AdminSettingsView from '@/views/admin/AdminSettingsView.vue'

/**
 * Vue Router 全局路由表与管理端鉴权守卫配置。
 */
const router = createRouter({
  history: createWebHistory(),
  scrollBehavior(to) {
    if (to.hash) {
      return { el: to.hash, behavior: 'smooth' }
    }
    return { top: 0 }
  },
  routes: [
    {
      path: ROUTE_PATHS.PORTAL_HOME,
      name: 'portal-home',
      component: PortalHomeView
    },
    {
      path: ROUTE_PATHS.RECHARGE_DETAIL,
      name: 'recharge-workbench',
      component: RechargeWorkbenchView
    },
    {
      path: ROUTE_PATHS.ADMIN_LOGIN,
      name: 'admin-login',
      component: AdminLoginView
    },
    {
      path: ROUTE_PATHS.ADMIN_ROOT,
      component: AdminLayout,
      meta: { requiresAdmin: true },
      redirect: ROUTE_PATHS.ADMIN_DASHBOARD,
      children: [
        {
          path: 'dashboard',
          name: 'admin-dashboard',
          component: AdminDashboardView
        },
        {
          path: 'plans',
          name: 'admin-plans',
          component: AdminPlansView
        },
        {
          path: 'cards',
          name: 'admin-cards',
          component: AdminCardsView
        },
        {
          path: 'tasks',
          name: 'admin-tasks',
          component: AdminTasksView
        },
        {
          path: 'agents',
          name: 'admin-agents',
          component: AdminAgentsView
        },
        {
          path: 'settings',
          name: 'admin-settings',
          component: AdminSettingsView
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: ROUTE_PATHS.PORTAL_HOME
    }
  ]
})

router.beforeEach(async (to) => {
  const authStore = useAdminAuthStore()
  if (to.matched.some((record) => record.meta.requiresAdmin)) {
    if (!authStore.isAuthenticated) {
      return ROUTE_PATHS.ADMIN_LOGIN
    }
    if (!authStore.profileLoaded) {
      await authStore.refreshProfile()
      if (!authStore.isAuthenticated) {
        return ROUTE_PATHS.ADMIN_LOGIN
      }
    }
  } else if (to.path === ROUTE_PATHS.ADMIN_LOGIN && authStore.isAuthenticated) {
    return ROUTE_PATHS.ADMIN_DASHBOARD
  }
  return true
})

export default router
