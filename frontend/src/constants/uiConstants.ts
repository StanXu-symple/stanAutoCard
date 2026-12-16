/**
 * 前端全局路由、接口路径、本地存储键与轮询阈值常量定义。
 * 前台门户包（8080 端口）与管理后台包（8081 端口）各自使用独立根路由空间，彻底物理隔离。
 */

export const ROUTE_PATHS = {
  // 前台公共门户、自助代充与教程合集专用路由（仅存在于 dist/portal）
  PORTAL_HOME: '/',
  RECHARGE_BASE: '/recharge',
  RECHARGE_DETAIL: '/recharge/:agentCode',
  TUTORIALS_BASE: '/tutorials',
  TUTORIAL_2FA: '/tutorials/2fa',
  TUTORIAL_RT_EXTRACT: '/tutorials/rt-extract',

  // 管理后台专用根级路由（仅存在于 dist/admin，无需手动拼接 /admin 前缀）
  ADMIN_LOGIN: '/login',
  ADMIN_DASHBOARD: '/dashboard',
  ADMIN_PLANS: '/plans',
  ADMIN_CARDS: '/cards',
  ADMIN_TASKS: '/tasks',
  ADMIN_AGENTS: '/agents',
  ADMIN_SETTINGS: '/settings'
} as const

export const API_ENDPOINTS = {
  PUBLIC_PORTAL: '/api/public/portal',
  PUBLIC_AGENT_PREFIX: '/api/public/agents/',
  PUBLIC_AGENT_RESOLVE: '/api/public/agents-resolve',
  PUBLIC_VERIFY_CARD: '/api/public/recharge/verify-card',
  PUBLIC_VALIDATE_CREDENTIAL: '/api/public/recharge/validate-credential',
  PUBLIC_SUBMIT_RECHARGE: '/api/public/recharge/submit',
  PUBLIC_TASK_PREFIX: '/api/public/recharge/tasks/',
  PUBLIC_BATCH_QUERY: '/api/public/cards/batch-query',

  ADMIN_LOGIN: '/api/admin/auth/login',
  ADMIN_ME: '/api/admin/auth/me',
  ADMIN_CHANGE_PASSWORD: '/api/admin/auth/change-password',
  ADMIN_DASHBOARD: '/api/admin/dashboard/summary',
  ADMIN_PLANS: '/api/admin/plans',
  ADMIN_CARDS: '/api/admin/cards',
  ADMIN_CARDS_GENERATE: '/api/admin/cards/generate',
  ADMIN_CARDS_IMPORT: '/api/admin/cards/import',
  ADMIN_CARDS_EXPORT: '/api/admin/cards/export',
  ADMIN_TASKS: '/api/admin/tasks',
  ADMIN_AGENTS: '/api/admin/agents',
  ADMIN_SETTINGS: '/api/admin/settings'
} as const

export const STORAGE_KEYS = {
  ADMIN_TOKEN: 'stan_autocard_admin_token',
  ADMIN_USERNAME: 'stan_autocard_admin_username',
  WORKBENCH_LOCALE: 'stan_autocard_locale'
} as const

export const UI_THRESHOLDS = {
  MAX_BATCH_QUERY_CARDS: 100,
  TASK_POLL_INTERVAL_MS: 1200,
  DEFAULT_PAGE_SIZE: 20,
  MIN_ADMIN_PASSWORD_LEN: 12
} as const

/**
 * 顶部「教程合集」菜单及其子菜单配置项定义。
 */
export interface TutorialMenuItem {
  key: string
  title: string
  description: string
  path: string
  icon: string
}

export const TUTORIAL_MENU_LABEL = '教程合集'

export const TUTORIAL_MENU_ITEMS: readonly TutorialMenuItem[] = [
  {
    key: '2fa',
    title: '2FA 取码站',
    description: '本地离线计算 6 位动态码，支持三段账号串自动提取',
    path: ROUTE_PATHS.TUTORIAL_2FA,
    icon: 'shield'
  },
  {
    key: 'rt-extract',
    title: 'RT 提取教程',
    description: '在自己电脑上安全提取 Google Antigravity RT 凭证',
    path: ROUTE_PATHS.TUTORIAL_RT_EXTRACT,
    icon: 'book'
  }
] as const

/**
 * 教程页相关官方开源工具外链常量（不包含任何第三方教程页面嵌入地址）。
 */
export const TUTORIAL_EXTERNAL_LINKS = {
  ANTIGRAVITY_MANAGER_GITHUB: 'https://github.com/lbjlaq/Antigravity-Manager',
  ANTIGRAVITY_OAUTH_NPM: 'https://www.npmjs.com/package/antigravity-oauth'
} as const

/**
 * 三步代充工作台中英文双语字典。
 */
export const WORKBENCH_I18N = {
  zh: {
    backPortal: '返回门户',
    switchService: '切换服务',
    tutorialCollection: '教程合集',
    officialChannel: '官方渠道',
    instantArrival: '极速到账',
    zeroPassword: '免密安全',
    howToRecharge: '如何充值？',
    howToGetToken: '如何获取凭据？',
    openTokenPage: '打开取号/获取凭据页面',
    estimatedTime: '充值需要多久？',
    step1Title: '激活卡密',
    step2Title: '绑定账号',
    step3Title: '开始充值',
    step1Header: '步骤 1 · 验证您的充值码',
    cardLabel: '充值卡密',
    cardPlaceholder: '粘贴您购买的充值卡密',
    cardHint: '购买卡密后将立即获得唯一充值编码，验证过程不会消耗卡密额度。',
    verifyAndContinue: '验证并继续',
    buyCardLink: '还没有卡密？前往购买',
    step2Header: '步骤 2 · 提交授权凭据',
    matchedPlan: '已匹配套餐',
    changeCard: '更换卡密',
    startRechargeNow: '确认提交并开始自动代充',
    step3Header: '步骤 3 · 自动代充进度追踪',
    taskNoLabel: '任务单号',
    receiptNoLabel: '官方回执单号',
    retrySafeHint: '本次充值未成功，您的卡密额度完好未扣除，请检查凭据后重新提交。',
    retryButton: '修改凭据并重试',
    newCardButton: '继续核销其他卡密',
    queryPanelTitle: '批量查询卡密状态',
    queryPlaceholder: '输入充值卡密，一行一个（最多 100 个）...',
    queryButton: '立即查询',
    queryLimitHint: '单次最多支持 100 张卡密'
  },
  en: {
    backPortal: 'Portal Home',
    switchService: 'Switch Service',
    tutorialCollection: 'Tutorials',
    officialChannel: 'Official Channel',
    instantArrival: 'Fast Activation',
    zeroPassword: 'No Password Needed',
    howToRecharge: 'How It Works',
    howToGetToken: 'How to Get Token',
    openTokenPage: 'Open Token Retrieval Page',
    estimatedTime: 'Estimated Time',
    step1Title: 'Verify Code',
    step2Title: 'Bind Token',
    step3Title: 'Recharge',
    step1Header: 'Step 1 · Verify Your Recharge Code',
    cardLabel: 'Recharge Code',
    cardPlaceholder: 'Paste your purchased recharge code',
    cardHint: 'Verifying your code checks plan eligibility without consuming it.',
    verifyAndContinue: 'Verify & Continue',
    buyCardLink: 'Need a code? Get Card Key',
    step2Header: 'Step 2 · Submit Authorization Token',
    matchedPlan: 'Matched Plan',
    changeCard: 'Change Code',
    startRechargeNow: 'Submit & Start Auto Recharge',
    step3Header: 'Step 3 · Live Recharge Progress',
    taskNoLabel: 'Task No.',
    receiptNoLabel: 'Receipt ID',
    retrySafeHint: 'Recharge did not complete. Your card code remains intact and ready to retry.',
    retryButton: 'Edit Token & Retry',
    newCardButton: 'Redeem Another Code',
    queryPanelTitle: 'Batch Query Card Status',
    queryPlaceholder: 'Enter card codes, one per line (up to 100)...',
    queryButton: 'Query Status',
    queryLimitHint: 'Up to 100 codes per query'
  }
} as const
