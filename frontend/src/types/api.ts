/**
 * 前后端通信接口 TypeScript 类型契约定义。
 */

export interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  items: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface NavLinkItem {
  label: string
  url: string
  external: boolean
}

export interface PublicAgentSummary {
  agentCode: string
  agentName: string
  routePath: string
  brandBadge: string
  subtitle: string
  estimatedDuration: string
  highlightBadges: string[]
}

export interface PublicPlanView {
  id: number
  agentCode: string
  agentName: string
  agentRoutePath: string
  planName: string
  tierCode: string
  priceText: string
  badgeText?: string
  description?: string
  features: string[]
  buyUrl: string
}

export interface PortalOverviewResponse {
  brandName: string
  heroTitle: string
  heroSubtitle: string
  primaryAgentCode: string
  buyCardUrl: string
  tutorialUrl: string
  supportUrl: string
  featureIntroUrl: string
  footerCopyright: string
  disclaimerText: string
  noticeBanner: string
  navLinks: NavLinkItem[]
  agents: PublicAgentSummary[]
  plans: PublicPlanView[]
}

export interface CredentialFieldSpec {
  fieldKey: string
  label: string
  fieldType: 'TEXT' | 'TEXTAREA' | 'PASSWORD' | 'SELECT'
  required: boolean
  placeholder: string
  helperText: string
  monospace: boolean
}

export interface AgentWorkbenchResponse {
  agentCode: string
  agentName: string
  routePath: string
  brandBadge: string
  subtitle: string
  estimatedDuration: string
  tokenGuideUrl: string
  howToRecharge: string
  howToGetToken: string
  buyCardUrl: string
  supportUrl: string
  highlightBadges: string[]
  credentialFields: CredentialFieldSpec[]
  plans: PublicPlanView[]
  availableAgents: PublicAgentSummary[]
}

export interface VerifyCardResponse {
  cardCode: string
  status: string
  statusLabel: string
  redeemable: boolean
  activeTaskNo?: string
  agentCode: string
  agentName: string
  agentRoutePath: string
  planId: number
  planName: string
  tierCode: string
  priceText: string
}

export interface TaskStepView {
  stepCode: string
  stepTitle: string
  status: 'WAITING' | 'RUNNING' | 'COMPLETED' | 'FAILED'
  statusLabel: string
  progressPercent: number
  detailMessage: string
  updatedAt: string
}

export interface TaskProgressResponse {
  taskNo: string
  cardCode: string
  agentCode: string
  agentName: string
  planName: string
  tierCode: string
  maskedCredential: string
  status: 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED'
  statusLabel: string
  progressPercent: number
  currentStepTitle: string
  upstreamOrderId?: string
  resultMessage: string
  cardSafeToRetry: boolean
  createdAt: string
  finishedAt?: string
  steps: TaskStepView[]
}

export interface CardPublicStatusItem {
  cardCode: string
  exists: boolean
  status?: string
  statusLabel: string
  redeemable: boolean
  agentCode?: string
  agentName?: string
  agentRoutePath?: string
  planName?: string
  lastTaskNo?: string
  usedAt?: string
}

// ==================== 管理后台接口类型 ====================

export interface LoginResponse {
  token: string
  username: string
  mustChangePassword: boolean
  expiresInSeconds: number
}

export interface AdminProfileResponse {
  username: string
  mustChangePassword: boolean
}

export interface AgentStatusBrief {
  agentCode: string
  agentName: string
  routePath: string
  builtin: boolean
  enabled: boolean
  driverMode: string
  driverModeLabel: string
  healthy: boolean
  healthDetail: string
}

export interface DashboardSummaryResponse {
  totalCards: number
  unusedCards: number
  rechargingCards: number
  usedCards: number
  failedCards: number
  disabledCards: number
  todayUsedCards: number
  totalTasks: number
  processingTasks: number
  successTasks: number
  failedTasks: number
  todaySuccessTasks: number
  agents: AgentStatusBrief[]
}

export interface AdminPlanView {
  id: number
  agentCode: string
  agentName: string
  planName: string
  tierCode: string
  priceText: string
  badgeText?: string
  description?: string
  features: string[]
  buyUrl?: string
  status: 'ACTIVE' | 'OFFLINE'
  statusLabel: string
  sortOrder: number
  cardCount: number
  createdAt: string
  updatedAt: string
}

export interface AdminCardView {
  id: number
  cardCode: string
  batchNo: string
  planId: number
  planName: string
  agentCode: string
  agentName: string
  status: 'UNUSED' | 'RECHARGING' | 'USED' | 'FAILED' | 'DISABLED'
  statusLabel: string
  lastTaskNo?: string
  remark?: string
  usedAt?: string
  createdAt: string
  updatedAt: string
}

export interface BatchCardsResultResponse {
  batchNo: string
  createdCount: number
  skippedDuplicateCount: number
  generatedCodes: string[]
}

export interface AdminTaskView {
  id: number
  taskNo: string
  cardCode: string
  agentCode: string
  agentName: string
  planName: string
  tierCode: string
  driverMode: string
  driverModeLabel: string
  maskedCredential: string
  status: 'PENDING' | 'PROCESSING' | 'SUCCESS' | 'FAILED'
  statusLabel: string
  progressPercent: number
  currentStepTitle: string
  upstreamOrderId?: string
  resultMessage?: string
  createdAt: string
  finishedAt?: string
  steps: TaskStepView[]
}

export interface AdminAgentConfigView {
  agentCode: string
  agentName: string
  routePath: string
  builtin: boolean
  brandBadge: string
  subtitle: string
  enabled: boolean
  driverMode: 'SANDBOX' | 'HTTP_REMOTE'
  driverModeLabel: string
  upstreamApiUrl?: string
  apiKeyConfigured: boolean
  apiKeyMask?: string
  callbackSecretConfigured: boolean
  callbackSecretMask?: string
  tokenGuideUrl: string
  howToRecharge: string
  howToGetToken: string
  estimatedDuration: string
  highlightBadges: string[]
  timeoutSeconds: number
  sandboxStepDelayMs: number
  sortOrder: number
  planCount: number
  cardCount: number
  healthy: boolean
  healthDetail: string
  credentialFields: CredentialFieldSpec[]
  updatedAt: string
}

export interface PortalSettingsDto {
  brandName: string
  heroTitle: string
  heroSubtitle: string
  primaryAgentCode: string
  buyCardUrl: string
  tutorialUrl: string
  supportUrl: string
  featureIntroUrl: string
  footerCopyright: string
  disclaimerText: string
  noticeBanner: string
  navLinks: NavLinkItem[]
}
