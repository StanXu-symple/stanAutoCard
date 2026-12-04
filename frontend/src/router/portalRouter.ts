import { createRouter, createWebHistory } from 'vue-router'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import PortalHomeView from '@/views/PortalHomeView.vue'
import RechargeWorkbenchView from '@/views/RechargeWorkbenchView.vue'

/**
 * 公共门户与自助卡充专用路由表（仅打包进 dist/portal，运行于门户端口 8080）。
 * 支持标准路由 /recharge/:agentCode 以及管理员在后台自定义的任意站内代充路径。
 */
const portalRouter = createRouter({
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
      path: '/:customRoute(.*)+',
      name: 'custom-recharge-workbench',
      component: RechargeWorkbenchView
    }
  ]
})

export default portalRouter
