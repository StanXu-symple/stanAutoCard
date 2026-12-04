import { createRouter, createWebHistory } from 'vue-router'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import PortalHomeView from '@/views/PortalHomeView.vue'
import RechargeWorkbenchView from '@/views/RechargeWorkbenchView.vue'

/**
 * 公共门户与自助卡充专用路由表（仅打包进 dist/portal，运行于门户端口 8080）。
 * 不包含任何管理后台组件，从源码与产物层面彻底杜绝门户端口暴露后台页面。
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
      path: '/:pathMatch(.*)*',
      redirect: ROUTE_PATHS.PORTAL_HOME
    }
  ]
})

export default portalRouter
