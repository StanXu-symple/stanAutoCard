import { createRouter, createWebHistory } from 'vue-router'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import { useAdminAuthStore } from '@/stores/adminAuthStore'
import AdminLoginView from '@/views/admin/AdminLoginView.vue'
import AdminLayout from '@/views/admin/AdminLayout.vue'
import AdminDashboardView from '@/views/admin/AdminDashboardView.vue'
import AdminPlansView from '@/views/admin/AdminPlansView.vue'
import AdminCardsView from '@/views/admin/AdminCardsView.vue'
import AdminTasksView from '@/views/admin/AdminTasksView.vue'
import AdminAgentsView from '@/views/admin/AdminAgentsView.vue'
import AdminSettingsView from '@/views/admin/AdminSettingsView.vue'

/**
 * 管理后台专用路由表（仅打包进 dist/admin，运行于独立管理端口 8081）。
 * 1. 直接挂载在根路径（/、/login、/dashboard 等），无需手动加 /admin；
 * 2. 兼容旧式 /admin 与 /admin/* 书签自动无感跳转至对应根级路径；
 * 3. 完全不包含任何门户首页与卡密代充页面组件，彻底隔离前后台视图。
 */
const adminRouter = createRouter({
  history: createWebHistory(),
  scrollBehavior() {
    return { top: 0 }
  },
  routes: [
    {
      path: ROUTE_PATHS.ADMIN_LOGIN,
      name: 'admin-login',
      component: AdminLoginView
    },
    {
      path: '/',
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
    // 兼容习惯性输入 /admin 或 /admin/xxx 的访问方式，统一归一化至根级后台路径
    {
      path: '/admin',
      redirect: ROUTE_PATHS.ADMIN_DASHBOARD
    },
    {
      path: '/admin/:subpath(.*)+',
      redirect: (to) => {
        const raw = Array.isArray(to.params.subpath)
          ? to.params.subpath.join('/')
          : String(to.params.subpath || '')
        return `/${raw}`
      }
    },
    // 任何未知路径一律回到后台概览（未登录时由下方路由守卫自动转至 /login），绝不渲染门户页
    {
      path: '/:pathMatch(.*)*',
      redirect: ROUTE_PATHS.ADMIN_DASHBOARD
    }
  ]
})

adminRouter.beforeEach(async (to) => {
  document.title = 'StanAutoCard · 管理控制台'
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

export default adminRouter
