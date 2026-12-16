<script setup lang="ts">
/**
 * 多业务通用三步式自助代充工作台视图（/recharge/:agentCode）。
 * 完全由后端 agent-common 返回的动态能力描述符与凭据字段 Schema 驱动渲染，
 * 后期新增任意 *-agent 模块无需改写本工作台逻辑即可自动适配。
 */
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import BatchCardQueryPanel from '@/components/BatchCardQueryPanel.vue'
import {
  API_ENDPOINTS,
  ROUTE_PATHS,
  TUTORIAL_MENU_ITEMS,
  UI_THRESHOLDS,
  WORKBENCH_I18N
} from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'
import type { AgentWorkbenchResponse, PublicAgentSummary, TaskProgressResponse, VerifyCardResponse } from '@/types/api'
import { httpRequest } from '@/utils/http'

const route = useRoute()
const router = useRouter()
const portalStore = usePortalStore()

const workbench = ref<AgentWorkbenchResponse | null>(null)
const pageLoading = ref<boolean>(true)
const pageError = ref<string>('')

const currentStep = ref<1 | 2 | 3>(1)
const switcherOpen = ref<boolean>(false)
const tutorialMenuOpen = ref<boolean>(false)
const tutorialMenuRef = ref<HTMLElement | null>(null)

// 步骤 1 状态
const cardCodeInput = ref<string>('')
const verifyingCard = ref<boolean>(false)
const step1Error = ref<string>('')
const verifiedCard = ref<VerifyCardResponse | null>(null)

// 步骤 2 动态凭据状态
const credentialValues = reactive<Record<string, string>>({})
const submittingRecharge = ref<boolean>(false)
const step2Error = ref<string>('')

// 步骤 3 实时任务轮询状态
const taskProgress = ref<TaskProgressResponse | null>(null)
let pollTimer: number | null = null

const activeAgentCode = computed(() => workbench.value?.agentCode || String(route.params.agentCode || ''))
const t = computed(() => WORKBENCH_I18N[portalStore.locale])

function stopPolling() {
  if (pollTimer !== null) {
    window.clearInterval(pollTimer)
    pollTimer = null
  }
}

function resetWorkbenchFlow() {
  stopPolling()
  currentStep.value = 1
  verifiedCard.value = null
  taskProgress.value = null
  step1Error.value = ''
  step2Error.value = ''
  Object.keys(credentialValues).forEach((k) => {
    delete credentialValues[k]
  })
  workbench.value?.credentialFields.forEach((f) => {
    credentialValues[f.fieldKey] = ''
  })
}

async function loadWorkbenchData() {
  stopPolling()
  pageLoading.value = true
  pageError.value = ''
  try {
    let data: AgentWorkbenchResponse
    if (route.params.agentCode) {
      data = await httpRequest<AgentWorkbenchResponse>(
        `${API_ENDPOINTS.PUBLIC_AGENT_PREFIX}${encodeURIComponent(String(route.params.agentCode))}`
      )
    } else {
      data = await httpRequest<AgentWorkbenchResponse>(
        `${API_ENDPOINTS.PUBLIC_AGENT_RESOLVE}?routePath=${encodeURIComponent(route.path)}`
      )
    }
    workbench.value = data
    document.title = `${data.agentName} · 自助充值系统`
    resetWorkbenchFlow()

    // 若从批量查卡带入 ?code= 参数则自动填入
    if (typeof route.query.code === 'string' && route.query.code.trim()) {
      cardCodeInput.value = route.query.code.trim()
    }
  } catch (err) {
    if (!route.params.agentCode) {
      router.replace(ROUTE_PATHS.PORTAL_HOME)
      return
    }
    pageError.value = err instanceof Error ? err.message : '加载代充工作台失败'
  } finally {
    pageLoading.value = false
  }
}

function handleOutsideClick(event: MouseEvent) {
  if (!tutorialMenuOpen.value) return
  const target = event.target as Node | null
  if (tutorialMenuRef.value && target && !tutorialMenuRef.value.contains(target)) {
    tutorialMenuOpen.value = false
  }
}

onMounted(() => {
  loadWorkbenchData()
  document.addEventListener('click', handleOutsideClick)
})
onBeforeUnmount(() => {
  stopPolling()
  document.removeEventListener('click', handleOutsideClick)
})

watch(
  () => route.path,
  () => {
    switcherOpen.value = false
    tutorialMenuOpen.value = false
    loadWorkbenchData()
  }
)

function switchAgent(target: PublicAgentSummary) {
  switcherOpen.value = false
  if (target.agentCode === activeAgentCode.value) return
  const targetRoute = target.routePath || `${ROUTE_PATHS.RECHARGE_BASE}/${target.agentCode}`
  if (targetRoute.startsWith('http://') || targetRoute.startsWith('https://')) {
    window.open(targetRoute, '_blank', 'noopener,noreferrer')
    return
  }
  router.push(targetRoute)
}

async function handleVerifyCard() {
  step1Error.value = ''
  const trimmed = cardCodeInput.value.trim()
  if (!trimmed) {
    step1Error.value = '请粘贴您的充值卡密'
    return
  }

  verifyingCard.value = true
  try {
    const resp = await httpRequest<VerifyCardResponse>(API_ENDPOINTS.PUBLIC_VERIFY_CARD, {
      method: 'POST',
      body: JSON.stringify({
        cardCode: trimmed,
        expectedAgentCode: activeAgentCode.value
      })
    })
    verifiedCard.value = resp
    cardCodeInput.value = resp.cardCode

    // 若该卡密正处于执行中，自动恢复至步骤 3 展示实时进度
    if (resp.status === 'RECHARGING' && resp.activeTaskNo) {
      await fetchAndStartTaskPolling(resp.activeTaskNo)
      currentStep.value = 3
      return
    }

    currentStep.value = 2
  } catch (err) {
    step1Error.value = err instanceof Error ? err.message : '卡密验证未通过'
  } finally {
    verifyingCard.value = false
  }
}

async function handleSubmitRecharge() {
  if (!verifiedCard.value || !workbench.value) return
  step2Error.value = ''

  // 先执行凭据预检，确保格式有效再正式发起核销
  submittingRecharge.value = true
  try {
    await httpRequest(API_ENDPOINTS.PUBLIC_VALIDATE_CREDENTIAL, {
      method: 'POST',
      body: JSON.stringify({
        agentCode: workbench.value.agentCode,
        credentials: { ...credentialValues }
      })
    })

    const createdTask = await httpRequest<TaskProgressResponse>(API_ENDPOINTS.PUBLIC_SUBMIT_RECHARGE, {
      method: 'POST',
      body: JSON.stringify({
        cardCode: verifiedCard.value.cardCode,
        agentCode: workbench.value.agentCode,
        credentials: { ...credentialValues }
      })
    })

    taskProgress.value = createdTask
    currentStep.value = 3
    startPollingLoop(createdTask.taskNo)
  } catch (err) {
    step2Error.value = err instanceof Error ? err.message : '提交代充请求失败'
  } finally {
    submittingRecharge.value = false
  }
}

async function fetchAndStartTaskPolling(taskNo: string) {
  const detail = await httpRequest<TaskProgressResponse>(
    `${API_ENDPOINTS.PUBLIC_TASK_PREFIX}${encodeURIComponent(taskNo)}`
  )
  taskProgress.value = detail
  if (detail.status === 'PENDING' || detail.status === 'PROCESSING') {
    startPollingLoop(taskNo)
  }
}

function startPollingLoop(taskNo: string) {
  stopPolling()
  pollTimer = window.setInterval(async () => {
    try {
      const detail = await httpRequest<TaskProgressResponse>(
        `${API_ENDPOINTS.PUBLIC_TASK_PREFIX}${encodeURIComponent(taskNo)}`
      )
      taskProgress.value = detail
      if (detail.status === 'SUCCESS' || detail.status === 'FAILED') {
        stopPolling()
      }
    } catch {
      stopPolling()
    }
  }, UI_THRESHOLDS.TASK_POLL_INTERVAL_MS)
}

function handleRetryFromFailed() {
  stopPolling()
  step2Error.value = ''
  currentStep.value = 2
}

function handleRedeemAnother() {
  cardCodeInput.value = ''
  resetWorkbenchFlow()
}

function copyText(val?: string) {
  if (!val) return
  navigator.clipboard?.writeText(val)
}
</script>

<template>
  <div class="workbench-shell">
    <!-- 顶部极简浮动工具条 -->
    <header class="workbench-topbar">
      <div class="topbar-left">
        <router-link :to="ROUTE_PATHS.PORTAL_HOME" class="btn btn-outline btn-sm">
          <SvgIcon name="arrow-left" :size="15" />
          <span>{{ t.backPortal }}</span>
        </router-link>

        <!-- 多业务快速切换器 -->
        <div v-if="workbench" class="switcher-wrap">
          <button
            type="button"
            class="btn btn-outline btn-sm"
            :aria-label="t.switchService"
            @click="switcherOpen = !switcherOpen"
          >
            <span class="dot-indicator" />
            <strong>{{ workbench.agentName }}</strong>
            <SvgIcon name="chevron-down" :size="15" />
          </button>

          <div v-if="switcherOpen" class="switcher-menu">
            <button
              v-for="ag in workbench.availableAgents"
              :key="ag.agentCode"
              type="button"
              class="switcher-item"
              :class="{ active: ag.agentCode === workbench.agentCode }"
              @click="switchAgent(ag)"
            >
              <div>
                <strong>{{ ag.agentName }}</strong>
                <span>{{ ag.brandBadge }}</span>
              </div>
              <SvgIcon v-if="ag.agentCode === workbench.agentCode" name="check" :size="15" />
            </button>
          </div>
        </div>
      </div>

      <div class="topbar-right">
        <!-- 顶部「教程合集」下拉入口 -->
        <div ref="tutorialMenuRef" class="switcher-wrap">
          <button
            type="button"
            class="btn btn-outline btn-sm"
            aria-haspopup="menu"
            :aria-expanded="tutorialMenuOpen"
            @click="tutorialMenuOpen = !tutorialMenuOpen"
          >
            <SvgIcon name="book" :size="15" />
            <span>{{ t.tutorialCollection }}</span>
            <SvgIcon name="chevron-down" :size="14" />
          </button>

          <div v-if="tutorialMenuOpen" class="switcher-menu switcher-menu-right" role="menu">
            <router-link
              v-for="item in TUTORIAL_MENU_ITEMS"
              :key="item.key"
              :to="item.path"
              class="switcher-item"
              role="menuitem"
              @click="tutorialMenuOpen = false"
            >
              <div>
                <strong>{{ item.title }}</strong>
                <span>{{ item.description }}</span>
              </div>
              <SvgIcon name="arrow-right" :size="14" />
            </router-link>
          </div>
        </div>

        <button type="button" class="btn btn-outline btn-sm" @click="portalStore.toggleLocale()">
          <SvgIcon name="globe" :size="15" />
          <span>{{ portalStore.locale === 'zh' ? '中文 / EN' : 'EN / 中文' }}</span>
        </button>
      </div>
    </header>

    <main class="workbench-container">
      <div v-if="pageLoading" class="surface-card loading-box">正在加载代充工作台配置...</div>

      <div v-else-if="pageError" class="surface-card">
        <div class="alert-banner alert-error">
          <SvgIcon name="alert-circle" :size="18" />
          <span>{{ pageError }}</span>
        </div>
        <div style="margin-top: 16px">
          <router-link :to="ROUTE_PATHS.PORTAL_HOME" class="btn btn-primary">返回门户首页</router-link>
        </div>
      </div>

      <template v-else-if="workbench">
        <!-- 服务概览与动态 FAQ 卡片 -->
        <section class="surface-card hero-overview-card">
          <div class="overview-top">
            <span class="badge">{{ workbench.brandBadge }}</span>
            <h1 class="workbench-title">{{ workbench.agentName }}</h1>
            <p class="workbench-subtitle">{{ workbench.subtitle }}</p>

            <div v-if="workbench.highlightBadges?.length" class="tier-pills">
              <span v-for="(tag, idx) in workbench.highlightBadges" :key="idx" class="badge">
                {{ tag }}
              </span>
            </div>
          </div>

          <div class="trust-grid">
            <div class="trust-tile">
              <SvgIcon name="shield" :size="18" />
              <span>{{ t.officialChannel }}</span>
            </div>
            <div class="trust-tile">
              <SvgIcon name="zap" :size="18" />
              <span>{{ t.instantArrival }}</span>
            </div>
            <div class="trust-tile">
              <SvgIcon name="lock" :size="18" />
              <span>{{ t.zeroPassword }}</span>
            </div>
          </div>

          <div class="faq-list">
            <div class="faq-row">
              <strong>{{ t.howToRecharge }}</strong>
              <p>{{ workbench.howToRecharge }}</p>
            </div>
            <div class="faq-row">
              <strong>{{ t.howToGetToken }}</strong>
              <p>{{ workbench.howToGetToken }}</p>
              <a
                v-if="workbench.tokenGuideUrl"
                :href="workbench.tokenGuideUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="token-link-pill mono"
              >
                <span>{{ workbench.tokenGuideUrl }}</span>
                <SvgIcon name="external-link" :size="14" />
              </a>
            </div>
            <div class="faq-row">
              <strong>{{ t.estimatedTime }}</strong>
              <p>{{ workbench.estimatedDuration }}</p>
            </div>
          </div>
        </section>

        <!-- 三步式水平进度条（Stepper） -->
        <nav class="stepper-bar" aria-label="充值步骤">
          <div class="step-node" :class="{ active: currentStep === 1, done: currentStep > 1 }">
            <span class="step-circle tabular">
              <SvgIcon v-if="currentStep > 1" name="check" :size="15" />
              <template v-else>1</template>
            </span>
            <span class="step-label">{{ t.step1Title }}</span>
          </div>
          <div class="step-line" :class="{ filled: currentStep > 1 }" />
          <div class="step-node" :class="{ active: currentStep === 2, done: currentStep > 2 }">
            <span class="step-circle tabular">
              <SvgIcon v-if="currentStep > 2" name="check" :size="15" />
              <template v-else>2</template>
            </span>
            <span class="step-label">{{ t.step2Title }}</span>
          </div>
          <div class="step-line" :class="{ filled: currentStep > 2 }" />
          <div class="step-node" :class="{ active: currentStep === 3, done: taskProgress?.status === 'SUCCESS' }">
            <span class="step-circle tabular">
              <SvgIcon v-if="taskProgress?.status === 'SUCCESS'" name="check" :size="15" />
              <template v-else>3</template>
            </span>
            <span class="step-label">{{ t.step3Title }}</span>
          </div>
        </nav>

        <!-- 步骤 1：验证卡密 -->
        <section v-if="currentStep === 1" class="surface-card active-step-card">
          <h2 class="step-card-title">{{ t.step1Header }}</h2>
          <form @submit.prevent="handleVerifyCard">
            <label class="field-label" for="cardCodeInput">{{ t.cardLabel }}</label>
            <input
              id="cardCodeInput"
              v-model="cardCodeInput"
              type="text"
              maxlength="64"
              required
              class="input-control mono card-code-input"
              :placeholder="t.cardPlaceholder"
            />
            <p class="field-helper">{{ t.cardHint }}</p>

            <div v-if="step1Error" class="alert-banner alert-error" style="margin-bottom: 16px">
              <SvgIcon name="alert-circle" :size="17" />
              <span>{{ step1Error }}</span>
            </div>

            <button
              type="submit"
              class="btn btn-primary btn-lg"
              style="width: 100%"
              :disabled="verifyingCard"
            >
              <span>{{ verifyingCard ? '正在核验卡密...' : t.verifyAndContinue }}</span>
              <SvgIcon name="arrow-right" :size="17" />
            </button>
          </form>

          <div v-if="workbench.buyCardUrl" class="buy-card-foot">
            <a
              :href="workbench.buyCardUrl"
              :target="workbench.buyCardUrl.startsWith('http') ? '_blank' : undefined"
              rel="noopener noreferrer"
              class="inline-buy-link"
            >
              <span>{{ t.buyCardLink }}</span>
              <SvgIcon name="external-link" :size="13" />
            </a>
          </div>
        </section>

        <!-- 步骤 2：动态渲染目标业务凭据表单 -->
        <section v-else-if="currentStep === 2 && verifiedCard" class="surface-card active-step-card">
          <div class="matched-bar">
            <div>
              <span class="matched-caption">{{ t.matchedPlan }}</span>
              <strong class="matched-plan-name">{{ verifiedCard.planName }}（{{ verifiedCard.priceText }}）</strong>
              <span class="matched-code mono">{{ verifiedCard.cardCode }}</span>
            </div>
            <button type="button" class="btn btn-outline btn-sm" @click="currentStep = 1">
              {{ t.changeCard }}
            </button>
          </div>

          <div class="step2-title-row">
            <h2 class="step-card-title" style="margin: 0">{{ t.step2Header }}</h2>
            <a
              v-if="workbench.tokenGuideUrl"
              :href="workbench.tokenGuideUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="btn btn-outline btn-sm"
            >
              <span>{{ t.openTokenPage }}</span>
              <SvgIcon name="external-link" :size="14" />
            </a>
          </div>

          <form @submit.prevent="handleSubmitRecharge">
            <div
              v-for="field in workbench.credentialFields"
              :key="field.fieldKey"
              class="dynamic-field-block"
            >
              <label class="field-label" :for="field.fieldKey">
                <span>{{ field.label }}</span>
                <span v-if="field.required" class="req-star">*</span>
              </label>

              <textarea
                v-if="field.fieldType === 'TEXTAREA'"
                :id="field.fieldKey"
                v-model="credentialValues[field.fieldKey]"
                rows="5"
                :required="field.required"
                class="textarea-control"
                :class="{ mono: field.monospace }"
                :placeholder="field.placeholder"
              />
              <input
                v-else
                :id="field.fieldKey"
                v-model="credentialValues[field.fieldKey]"
                :type="field.fieldType === 'PASSWORD' ? 'password' : 'text'"
                :required="field.required"
                class="input-control"
                :class="{ mono: field.monospace }"
                :placeholder="field.placeholder"
              />
              <p v-if="field.helperText" class="field-helper">{{ field.helperText }}</p>
            </div>

            <div v-if="step2Error" class="alert-banner alert-error" style="margin-bottom: 16px">
              <SvgIcon name="alert-circle" :size="17" />
              <span>{{ step2Error }}</span>
            </div>

            <button
              type="submit"
              class="btn btn-primary btn-lg"
              style="width: 100%"
              :disabled="submittingRecharge"
            >
              <SvgIcon name="zap" :size="17" />
              <span>{{ submittingRecharge ? '正在校验并提交...' : t.startRechargeNow }}</span>
            </button>
          </form>
        </section>

        <!-- 步骤 3：实时进度时间线与回执 -->
        <section v-else-if="currentStep === 3 && taskProgress" class="surface-card active-step-card">
          <div class="task-head-row">
            <h2 class="step-card-title" style="margin: 0">{{ t.step3Header }}</h2>
            <span
              class="badge"
              :class="{
                'badge-success': taskProgress.status === 'SUCCESS',
                'badge-danger': taskProgress.status === 'FAILED',
                'badge-warning': taskProgress.status === 'PROCESSING' || taskProgress.status === 'PENDING'
              }"
            >
              {{ taskProgress.statusLabel }}
            </span>
          </div>

          <!-- 极简线性进度条 -->
          <div class="progress-track" role="progressbar" :aria-valuenow="taskProgress.progressPercent">
            <div class="progress-fill" :style="{ width: `${taskProgress.progressPercent}%` }" />
          </div>

          <div class="task-meta-grid">
            <div class="meta-cell">
              <span>{{ t.taskNoLabel }}</span>
              <strong class="mono copyable" @click="copyText(taskProgress.taskNo)">
                {{ taskProgress.taskNo }}
              </strong>
            </div>
            <div class="meta-cell">
              <span>{{ t.matchedPlan }}</span>
              <strong>{{ taskProgress.planName }}</strong>
            </div>
            <div v-if="taskProgress.upstreamOrderId" class="meta-cell">
              <span>{{ t.receiptNoLabel }}</span>
              <strong class="mono copyable" @click="copyText(taskProgress.upstreamOrderId)">
                {{ taskProgress.upstreamOrderId }}
              </strong>
            </div>
          </div>

          <!-- 阶段节点轨迹时间线 -->
          <ol class="timeline-list">
            <li v-for="step in taskProgress.steps" :key="step.stepCode" class="timeline-item">
              <span
                class="timeline-dot"
                :class="{
                  done: step.status === 'COMPLETED',
                  fail: step.status === 'FAILED',
                  running: step.status === 'RUNNING'
                }"
              >
                <SvgIcon v-if="step.status === 'COMPLETED'" name="check" :size="13" />
                <SvgIcon v-else-if="step.status === 'FAILED'" name="x" :size="13" />
              </span>
              <div class="timeline-content">
                <div class="timeline-row-top">
                  <strong>{{ step.stepTitle }}</strong>
                  <span class="mono timeline-time">{{ step.updatedAt }}</span>
                </div>
                <p>{{ step.detailMessage }}</p>
              </div>
            </li>
          </ol>

          <!-- 成功横幅 -->
          <div v-if="taskProgress.status === 'SUCCESS'" class="alert-banner alert-success" style="margin-top: 16px">
            <SvgIcon name="check" :size="18" />
            <span>{{ taskProgress.resultMessage }}</span>
          </div>

          <!-- 失败防吞卡提示与重试操作 -->
          <div v-if="taskProgress.status === 'FAILED'" class="alert-banner alert-error" style="margin-top: 16px">
            <SvgIcon name="alert-circle" :size="18" />
            <div>
              <div><strong>{{ taskProgress.resultMessage }}</strong></div>
              <div style="margin-top: 4px; font-size: 13px">{{ t.retrySafeHint }}</div>
            </div>
          </div>

          <div class="step3-actions">
            <button
              v-if="taskProgress.status === 'FAILED'"
              type="button"
              class="btn btn-primary"
              @click="handleRetryFromFailed"
            >
              <SvgIcon name="refresh" :size="16" />
              <span>{{ t.retryButton }}</span>
            </button>
            <button
              v-if="taskProgress.status === 'SUCCESS' || taskProgress.status === 'FAILED'"
              type="button"
              class="btn btn-outline"
              @click="handleRedeemAnother"
            >
              <span>{{ t.newCardButton }}</span>
            </button>
          </div>
        </section>

        <!-- 底部批量查询卡密状态手风琴 -->
        <BatchCardQueryPanel :locale="portalStore.locale" />

        <footer class="workbench-footer">
          <div>{{ workbench.agentName }}</div>
          <div class="footer-sub">{{ t.officialChannel }} · {{ t.zeroPassword }} · {{ t.instantArrival }}</div>
        </footer>
      </template>
    </main>
  </div>
</template>

<style scoped>
.workbench-shell {
  min-height: 100vh;
  background-color: var(--color-bg-subtle);
  padding-bottom: var(--space-12);
}

.workbench-topbar {
  max-width: var(--container-workbench);
  margin: 0 auto;
  padding: var(--space-4) var(--space-4) 0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.topbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.topbar-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.switcher-wrap {
  position: relative;
}

.dot-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: var(--color-primary);
}

.switcher-menu {
  position: absolute;
  top: calc(100% + 6px);
  left: 0;
  z-index: 50;
  min-width: 240px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 6px;
  box-shadow: var(--shadow-overlay);
}

.switcher-menu-right {
  left: auto;
  right: 0;
  min-width: 270px;
}

.switcher-item {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  border: none;
  border-radius: var(--radius-sm);
  background: transparent;
  text-align: left;
  font-family: var(--font-sans);
  cursor: pointer;
}

.switcher-item:hover,
.switcher-item.active {
  background-color: var(--color-bg-subtle);
}

.switcher-item strong {
  display: block;
  font-size: 13px;
}

.switcher-item span {
  font-size: 11px;
  color: var(--color-text-muted);
}

.workbench-container {
  max-width: var(--container-workbench);
  margin: var(--space-6) auto 0;
  padding: 0 var(--space-4);
  display: flex;
  flex-direction: column;
  gap: var(--space-6);
}

.surface-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
}

.active-step-card {
  border-color: var(--color-border-strong);
}

.loading-box {
  text-align: center;
  color: var(--color-text-secondary);
  padding: var(--space-12);
}

.workbench-title {
  margin: 12px 0 6px;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.workbench-subtitle {
  margin: 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.tier-pills {
  margin-top: 14px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.trust-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin: var(--space-6) 0;
}

.trust-tile {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background-color: var(--color-bg-subtle);
  font-size: 13px;
  font-weight: 500;
}

.faq-list {
  border-top: 1px solid var(--color-border);
  padding-top: var(--space-4);
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.faq-row strong {
  display: block;
  font-size: 14px;
  margin-bottom: 3px;
}

.faq-row p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.token-link-pill {
  margin-top: 8px;
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 10px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background-color: var(--color-bg-subtle);
  font-size: 12px;
  color: var(--color-accent);
  word-break: break-all;
}

.stepper-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-4);
}

.step-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
}

.step-circle {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  border: 1px solid var(--color-border);
  background-color: var(--color-bg);
  color: var(--color-text-muted);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 600;
}

.step-node.active .step-circle,
.step-node.done .step-circle {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
  color: #ffffff;
}

.step-label {
  font-size: 12px;
  font-weight: 500;
  color: var(--color-text-secondary);
}

.step-node.active .step-label {
  color: var(--color-text-primary);
  font-weight: 600;
}

.step-line {
  flex: 1;
  height: 1px;
  background-color: var(--color-border);
  margin: 0 12px 20px;
}

.step-line.filled {
  background-color: var(--color-primary);
}

.step-card-title {
  margin: 0 0 18px;
  font-size: 18px;
  font-weight: 700;
}

.card-code-input {
  font-size: 16px;
  padding: 13px 16px;
  letter-spacing: 0.03em;
  background-color: var(--color-bg-subtle);
}

.field-helper {
  margin: 8px 0 18px;
  font-size: 13px;
  color: var(--color-text-muted);
}

.buy-card-foot {
  margin-top: 16px;
  text-align: center;
}

.inline-buy-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: var(--color-text-secondary);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.matched-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  background-color: var(--color-bg-subtle);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  margin-bottom: 20px;
  flex-wrap: wrap;
}

.matched-caption {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.matched-plan-name {
  display: block;
  font-size: 14px;
}

.matched-code {
  font-size: 12px;
  color: var(--color-text-secondary);
}

.step2-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 18px;
  flex-wrap: wrap;
}

.dynamic-field-block {
  margin-bottom: 16px;
}

.req-star {
  color: var(--color-danger);
  margin-left: 4px;
}

.task-head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.progress-track {
  width: 100%;
  height: 6px;
  background-color: var(--color-surface-muted);
  border-radius: var(--radius-pill);
  overflow: hidden;
  margin-bottom: 18px;
}

.progress-fill {
  height: 100%;
  background-color: var(--color-primary);
  transition: width 300ms ease;
}

.task-meta-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 10px;
  padding: 12px;
  background-color: var(--color-bg-subtle);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  margin-bottom: 20px;
}

.meta-cell span {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.meta-cell strong {
  font-size: 13px;
}

.copyable {
  cursor: pointer;
  text-decoration: underline;
  text-decoration-style: dotted;
}

.timeline-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.timeline-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.timeline-dot {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 1px solid var(--color-border);
  background-color: var(--color-bg-subtle);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 2px;
}

.timeline-dot.done {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
  color: #ffffff;
}

.timeline-dot.fail {
  background-color: var(--color-danger);
  border-color: var(--color-danger);
  color: #ffffff;
}

.timeline-dot.running {
  border-color: var(--color-accent);
}

.timeline-content {
  flex: 1;
}

.timeline-row-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.timeline-row-top strong {
  font-size: 14px;
}

.timeline-time {
  font-size: 12px;
  color: var(--color-text-muted);
}

.timeline-content p {
  margin: 3px 0 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.step3-actions {
  margin-top: 18px;
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
}

.workbench-footer {
  text-align: center;
  font-size: 13px;
  color: var(--color-text-muted);
  padding-top: var(--space-4);
}

.footer-sub {
  font-size: 12px;
  margin-top: 2px;
}

@media (max-width: 600px) {
  .trust-grid {
    grid-template-columns: 1fr;
  }
}
</style>
