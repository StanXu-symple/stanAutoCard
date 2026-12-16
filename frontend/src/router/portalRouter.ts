import { createRouter, createWebHistory } from 'vue-router'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import PortalHomeView from '@/views/PortalHomeView.vue'
import RechargeWorkbenchView from '@/views/RechargeWorkbenchView.vue'
import Tutorial2faView from '@/views/tutorials/Tutorial2faView.vue'
import TutorialRtExtractView from '@/views/tutorials/TutorialRtExtractView.vue'

/**
 * 公共门户、自助卡充与教程合集专用路由表（仅打包进 dist/portal，运行于门户端口 8080）。
 * 支持标准路由 /recharge/:agentCode、内置原生教程页 /tutorials/*，以及管理员在后台自定义的任意站内代充路径。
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
      path: ROUTE_PATHS.TUTORIALS_BASE,
      redirect: ROUTE_PATHS.TUTORIAL_RT_EXTRACT
    },
    {
      path: ROUTE_PATHS.TUTORIAL_2FA,
      name: 'tutorial-2fa',
      component: Tutorial2faView
    },
    {
      path: ROUTE_PATHS.TUTORIAL_RT_EXTRACT,
      name: 'tutorial-rt-extract',
      component: TutorialRtExtractView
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
