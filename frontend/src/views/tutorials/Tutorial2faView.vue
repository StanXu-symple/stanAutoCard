<script setup lang="ts">
/**
 * 教程合集 — 原生站内「2FA 取码站」视图（/tutorials/2fa）。
 * 纯浏览器本地离线计算 RFC 6238 TOTP（6 位 30 秒动态码），密钥绝不上传、不存储、不联网；
 * 支持直接粘贴 Base32 密钥、三段拼接串（账号-----密码-----2FA密钥）以及 otpauth:// URI 自动提取。
 */
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import PortalHeader from '@/components/PortalHeader.vue'
import PortalFooter from '@/components/PortalFooter.vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { ROUTE_PATHS, TUTORIAL_MENU_ITEMS, TUTORIAL_MENU_LABEL } from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'
import {
  computeTotpSnapshot,
  copyToClipboard,
  formatLocalClock,
  parseTotpInput,
  TOTP_DEFAULTS
} from '@/utils/totp'

const portalStore = usePortalStore()

const secretInput = ref<string>('')
const nowMs = ref<number>(Date.now())
const copiedCode = ref<string>('')
const pasteFeedback = ref<string>('')
const textareaRef = ref<HTMLTextAreaElement | null>(null)

let tickTimer: number | null = null
let copyResetTimer: number | null = null

const parsed = computed(() => parseTotpInput(secretInput.value))

const snapshot = computed(() => {
  if (parsed.value.status !== 'valid' || !parsed.value.secretBytes) {
    return null
  }
  return computeTotpSnapshot(
    parsed.value.secretBytes,
    nowMs.value,
    parsed.value.period,
    parsed.value.digits
  )
})

const localClockText = computed(() => formatLocalClock(new Date(nowMs.value)))

const idleProgressPercent = computed(() => {
  const periodMs = TOTP_DEFAULTS.PERIOD_SECONDS * 1000
  const elapsed = ((nowMs.value % periodMs) + periodMs) % periodMs
  return Math.max(0, Math.min(100, ((periodMs - elapsed) / periodMs) * 100))
})

const barWidthStyle = computed(() => {
  const percent = snapshot.value ? snapshot.value.progressPercent : idleProgressPercent.value
  return `${percent.toFixed(1)}%`
})

const codeLeftPart = computed(() => {
  if (!snapshot.value) return '–––'
  const code = snapshot.value.currentCode
  const splitIdx = Math.ceil(code.length / 2)
  return code.slice(0, splitIdx)
})

const codeRightPart = computed(() => {
  if (!snapshot.value) return '–––'
  const code = snapshot.value.currentCode
  const splitIdx = Math.ceil(code.length / 2)
  return code.slice(splitIdx)
})

const statusState = computed<'idle' | 'invalid' | 'live' | 'expiring'>(() => {
  if (parsed.value.status === 'invalid') return 'invalid'
  if (!snapshot.value) return 'idle'
  return snapshot.value.isExpiring ? 'expiring' : 'live'
})

const statusText = computed(() => {
  switch (statusState.value) {
    case 'live':
      return '正在实时计算'
    case 'expiring':
      return '即将换新码'
    case 'invalid':
      return '密钥有问题'
    default:
      return '等待粘贴密钥'
  }
})

const extractChipText = computed(() => {
  if (parsed.value.status !== 'valid') return ''
  if (parsed.value.extractedSource === 'triplet') {
    return '已自动提取第三段密钥'
  }
  if (parsed.value.extractedSource === 'otpauth') {
    return '已自动提取 URI 中的密钥'
  }
  return ''
})

const tapHintText = computed(() => {
  if (copiedCode.value) {
    return `已复制 ${copiedCode.value}，去登录框粘贴吧`
  }
  if (pasteFeedback.value) {
    return pasteFeedback.value
  }
  if (parsed.value.status === 'invalid') {
    return '密钥有问题，改好后验证码会自动出现'
  }
  if (snapshot.value) {
    return '点验证码就能复制'
  }
  return '粘贴密钥后，这里会显示 6 位验证码'
})

const digitsAriaLabel = computed(() => {
  if (!snapshot.value) {
    return '验证码，粘贴密钥后可点击复制'
  }
  const spaced = snapshot.value.currentCode.split('').join(' ')
  return `验证码 ${spaced}，点击复制`
})

watch(secretInput, () => {
  pasteFeedback.value = ''
  clearCopiedState()
})

onMounted(() => {
  const brand = portalStore.overview?.brandName || 'StanAutoCard'
  document.title = `2FA 取码站 · ${TUTORIAL_MENU_LABEL} · ${brand}`

  tickTimer = window.setInterval(() => {
    nowMs.value = Date.now()
  }, 200)
})

onBeforeUnmount(() => {
  if (tickTimer !== null) {
    window.clearInterval(tickTimer)
    tickTimer = null
  }
  clearCopiedState()
})

function clearCopiedState() {
  copiedCode.value = ''
  if (copyResetTimer !== null) {
    window.clearTimeout(copyResetTimer)
    copyResetTimer = null
  }
}

async function handlePasteFromClipboard() {
  pasteFeedback.value = ''
  if (!navigator.clipboard || typeof navigator.clipboard.readText !== 'function') {
    pasteFeedback.value = '浏览器不让直接读剪贴板，长按输入框粘贴吧'
    textareaRef.value?.focus()
    return
  }

  try {
    const clipText = await navigator.clipboard.readText()
    if (!clipText.trim()) {
      pasteFeedback.value = '剪贴板里暂时没有文本，请先复制密钥后再粘贴'
      textareaRef.value?.focus()
      return
    }
    secretInput.value = clipText
  } catch {
    pasteFeedback.value = '浏览器不让直接读剪贴板，长按输入框粘贴吧'
    textareaRef.value?.focus()
  }
}

function handleClear() {
  secretInput.value = ''
  pasteFeedback.value = ''
  clearCopiedState()
  textareaRef.value?.focus()
}

async function handleCopyCode() {
  if (!snapshot.value) return
  const code = snapshot.value.currentCode
  const ok = await copyToClipboard(code)
  if (!ok) {
    pasteFeedback.value = '自动复制失败，请手动选中 6 位数字复制'
    return
  }
  clearCopiedState()
  copiedCode.value = code
  copyResetTimer = window.setTimeout(() => {
    copiedCode.value = ''
    copyResetTimer = null
  }, 2200)
}
</script>

<template>
  <div class="tutorial-shell">
    <PortalHeader />

    <main class="tutorial-main">
      <div class="totp-container">
        <!-- 顶部教程合集面包屑与快捷切换条 -->
        <div class="subnav-bar" aria-label="教程合集导航">
          <div class="subnav-breadcrumb">
            <SvgIcon name="book" :size="15" />
            <span>{{ TUTORIAL_MENU_LABEL }}</span>
          </div>
          <div class="subnav-pills">
            <router-link
              v-for="item in TUTORIAL_MENU_ITEMS"
              :key="item.key"
              :to="item.path"
              class="subnav-pill"
              :class="{ active: item.path === ROUTE_PATHS.TUTORIAL_2FA }"
            >
              <SvgIcon :name="item.icon" :size="14" />
              <span>{{ item.title }}</span>
            </router-link>
          </div>
        </div>

        <!-- 头部标题区 -->
        <header class="page-head">
          <span class="badge badge-success security-badge">
            <SvgIcon name="shield" :size="14" />
            <span>本地计算，密钥不出浏览器</span>
          </span>

          <h1 class="page-title">粘贴密钥，立刻取码</h1>
          <p class="page-subtitle">
            只贴 2FA 密钥就行；贴整串
            <code class="inline-code mono">账号-----密码-----2FA密钥</code>
            也会自动提取第三段。
          </p>
        </header>

        <!-- 密钥输入卡片 -->
        <section class="surface-card input-card" aria-label="2FA 密钥输入">
          <label class="field-label" for="totp-secret-input">2FA 密钥</label>
          <textarea
            id="totp-secret-input"
            ref="textareaRef"
            v-model="secretInput"
            rows="3"
            class="textarea-control secret-textarea mono"
            :class="{ invalid: parsed.status === 'invalid' }"
            autocomplete="off"
            autocapitalize="off"
            autocorrect="off"
            spellcheck="false"
            placeholder="把密钥粘贴到这里，例如 JBSWY3DPEHPK3PXP&#10;也可以整串粘贴：账号-----密码-----密钥"
          />

          <div class="action-row">
            <button type="button" class="btn btn-outline" @click="handlePasteFromClipboard">
              <SvgIcon name="clipboard" :size="15" />
              <span>从剪贴板粘贴</span>
            </button>
            <button
              type="button"
              class="btn btn-outline"
              :disabled="!secretInput"
              @click="handleClear"
            >
              <SvgIcon name="trash" :size="15" />
              <span>清空</span>
            </button>

            <span v-if="extractChipText" class="badge badge-success extract-chip">
              <SvgIcon name="check" :size="13" />
              <span>{{ extractChipText }}</span>
            </span>
          </div>

          <div
            v-if="parsed.status === 'invalid' && parsed.errorMessage"
            class="alert-banner alert-error error-box"
            role="alert"
          >
            <SvgIcon name="alert-circle" :size="17" />
            <span>{{ parsed.errorMessage }}</span>
          </div>
        </section>

        <!-- 实时动态验证码展示卡片 -->
        <section class="surface-card code-card" aria-label="当前验证码">
          <div class="code-head">
            <span class="code-label">当前验证码</span>
            <span class="status-pill" :class="statusState">
              <span class="status-dot" />
              <span>{{ statusText }}</span>
            </span>
          </div>

          <button
            type="button"
            class="digits-display mono"
            :class="{
              empty: !snapshot,
              expiring: statusState === 'expiring'
            }"
            :disabled="!snapshot"
            :aria-label="digitsAriaLabel"
            @click="handleCopyCode"
          >
            <span>{{ codeLeftPart }}</span>
            <span class="digits-gap" aria-hidden="true" />
            <span>{{ codeRightPart }}</span>
          </button>

          <p class="tap-hint" :class="{ copied: Boolean(copiedCode) }">
            {{ tapHintText }}
          </p>

          <div class="progress-track" aria-hidden="true">
            <div
              class="progress-bar"
              :class="{
                live: statusState === 'live',
                expiring: statusState === 'expiring'
              }"
              :style="{ width: barWidthStyle }"
            />
          </div>

          <div class="meta-row tabular">
            <span v-if="snapshot">
              还剩 <strong>{{ snapshot.remainingSeconds }} 秒</strong> 换新码
            </span>
            <span v-else>每 {{ TOTP_DEFAULTS.PERIOD_SECONDS }} 秒换一个新码</span>

            <span class="clock-meta">
              <SvgIcon name="clock" :size="14" />
              <span>本机时间 <strong class="mono">{{ localClockText }}</strong></span>
            </span>
          </div>

          <div class="next-row">
            <span class="next-code-label">
              下一个
              <strong class="mono next-code-value">
                {{ snapshot ? snapshot.nextCode : '––––––' }}
              </strong>
            </span>

            <button
              type="button"
              class="btn btn-primary copy-code-btn"
              :disabled="!snapshot"
              @click="handleCopyCode"
            >
              <SvgIcon :name="copiedCode ? 'check' : 'copy'" :size="16" />
              <span>{{ copiedCode ? '已复制' : '复制验证码' }}</span>
            </button>
          </div>
        </section>

        <!-- 登录使用步骤 -->
        <section class="surface-card steps-card" aria-label="登录时这样用">
          <h2 class="steps-title">登录时这样用</h2>
          <ol class="usage-steps">
            <li>
              <span class="step-num mono">1</span>
              <p>输完账号密码，如果卡在安全码页面，点<strong>「试试其他方式」</strong>。</p>
            </li>
            <li>
              <span class="step-num mono">2</span>
              <p>选<strong>「从 Google 身份验证器应用获取验证码」</strong>。</p>
            </li>
            <li>
              <span class="step-num mono">3</span>
              <p>把上面的 6 位码填进去。只剩几秒时，等下一个码再填更稳。</p>
            </li>
          </ol>
        </section>

        <!-- 隐私与时间校准说明 -->
        <p class="security-footnote">
          <strong>密钥不上传、不存储、不联网</strong>，验证码全部在这台设备的浏览器里算，关掉页面就什么都不留。码对不上时，先检查手机或电脑的时间是否准确——时间差太多，算出的码就会错。
        </p>

        <!-- 关联教程引导 -->
        <div class="related-card">
          <div class="related-copy">
            <strong>正在提取 Google Antigravity RT？</strong>
            <span>查看完整的本地图形界面与命令行 RT 提取操作指南。</span>
          </div>
          <router-link :to="ROUTE_PATHS.TUTORIAL_RT_EXTRACT" class="btn btn-outline btn-sm">
            <span>查看 RT 提取教程</span>
            <SvgIcon name="arrow-right" :size="15" />
          </router-link>
        </div>
      </div>
    </main>

    <PortalFooter />
  </div>
</template>

<style scoped>
.tutorial-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: var(--color-bg-subtle);
}

.tutorial-main {
  flex: 1;
  padding: var(--space-8) var(--space-4) var(--space-16);
}

.totp-container {
  width: 100%;
  max-width: 640px;
  margin: 0 auto;
}

.subnav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-bottom: var(--space-6);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-border);
}

.subnav-breadcrumb {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-secondary);
}

.subnav-pills {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}

.subnav-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  border-radius: var(--radius-sm);
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

.subnav-pill:hover {
  color: var(--color-text-primary);
}

.subnav-pill.active {
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  font-weight: 600;
  box-shadow: 0 1px 2px rgba(9, 9, 11, 0.05);
}

.page-head {
  margin-bottom: var(--space-6);
}

.security-badge {
  font-weight: 600;
}

.page-title {
  margin: 14px 0 8px;
  font-size: clamp(1.75rem, 4vw, 2.25rem);
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.03em;
  color: var(--color-text-primary);
}

.page-subtitle {
  margin: 0;
  font-size: 15px;
  line-height: 1.65;
  color: var(--color-text-secondary);
}

.inline-code {
  font-size: 13px;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 1px 6px;
  color: var(--color-text-primary);
  white-space: nowrap;
}

.surface-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  padding: var(--space-6);
  margin-bottom: var(--space-4);
}

.secret-textarea {
  min-height: 92px;
  font-size: 15px;
  word-break: break-all;
}

.secret-textarea::placeholder {
  font-family: var(--font-sans);
  font-size: 14px;
  color: var(--color-text-muted);
}

.secret-textarea.invalid {
  border-color: var(--color-danger);
  background-color: var(--color-danger-bg);
}

.action-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin-top: var(--space-3);
}

.extract-chip {
  padding: 5px 11px;
  font-size: 12px;
  font-weight: 600;
}

.error-box {
  margin-top: var(--space-3);
}

.code-card {
  padding: var(--space-6);
}

.code-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
}

.code-label {
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-secondary);
}

.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-muted);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background-color: var(--color-border);
  flex-shrink: 0;
}

.status-pill.live {
  color: var(--color-success);
}

.status-pill.live .status-dot {
  background-color: var(--color-success);
}

.status-pill.expiring {
  color: var(--color-warning);
}

.status-pill.expiring .status-dot {
  background-color: var(--color-warning);
}

.status-pill.invalid {
  color: var(--color-danger);
}

.status-pill.invalid .status-dot {
  background-color: var(--color-danger);
}

.digits-display {
  display: block;
  width: 100%;
  margin: 12px 0 6px;
  padding: 10px 0 6px;
  border: 1px solid transparent;
  border-radius: var(--radius-lg);
  background: transparent;
  text-align: center;
  font-size: clamp(2.85rem, 11vw, 4.5rem);
  font-weight: 700;
  letter-spacing: 0.06em;
  line-height: 1.1;
  color: var(--color-text-primary);
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast),
    border-color var(--transition-fast);
}

.digits-display:hover:not(:disabled) {
  background-color: var(--color-bg-subtle);
  border-color: var(--color-border);
}

.digits-display:disabled {
  cursor: default;
}

.digits-display.empty {
  color: var(--color-border);
}

.digits-display.expiring {
  color: var(--color-warning);
}

.digits-gap {
  display: inline-block;
  width: 0.34em;
}

.tap-hint {
  text-align: center;
  font-size: 13px;
  color: var(--color-text-muted);
  margin: 0 0 var(--space-4);
  min-height: 20px;
}

.tap-hint.copied {
  color: var(--color-success);
  font-weight: 600;
}

.progress-track {
  height: 7px;
  border-radius: var(--radius-pill);
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  border-radius: var(--radius-pill);
  background-color: var(--color-text-muted);
  transition: width 200ms linear, background-color var(--transition-fast);
}

.progress-bar.live {
  background-color: var(--color-success);
}

.progress-bar.expiring {
  background-color: var(--color-warning);
}

.meta-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 6px 16px;
  margin-top: 10px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.meta-row strong {
  color: var(--color-text-primary);
  font-weight: 600;
}

.clock-meta {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.next-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  margin-top: var(--space-4);
  padding-top: var(--space-4);
  border-top: 1px dashed var(--color-border);
}

.next-code-label {
  font-size: 14px;
  color: var(--color-text-secondary);
}

.next-code-value {
  font-size: 19px;
  letter-spacing: 0.14em;
  color: var(--color-text-primary);
  margin-left: 8px;
}

.copy-code-btn {
  min-width: 136px;
}

.steps-card {
  padding: var(--space-6);
}

.steps-title {
  margin: 0 0 var(--space-4);
  font-size: 17px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.usage-steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.usage-steps li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.step-num {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  color: var(--color-text-primary);
  font-size: 13px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 1px;
}

.usage-steps p {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.6;
  color: var(--color-text-secondary);
}

.usage-steps strong {
  color: var(--color-text-primary);
  font-weight: 600;
}

.security-footnote {
  margin: var(--space-4) 4px 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--color-text-muted);
}

.security-footnote strong {
  color: var(--color-text-primary);
}

.related-card {
  margin-top: var(--space-6);
  padding: var(--space-4) var(--space-6);
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
  flex-wrap: wrap;
}

.related-copy strong {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 2px;
}

.related-copy span {
  font-size: 13px;
  color: var(--color-text-secondary);
}

@media (max-width: 600px) {
  .tutorial-main {
    padding: var(--space-6) var(--space-4) var(--space-12);
  }
  .surface-card {
    padding: var(--space-4);
  }
  .copy-code-btn {
    width: 100%;
  }
  .related-card {
    padding: var(--space-4);
  }
}
</style>
