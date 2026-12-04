<script setup lang="ts">
/**
 * 极简主义（Minimalist）公共门户首页视图。
 * 对标 https://gmn.gptai.cc/ 功能布局，支持动态接入 Gemini 代充、GPT 代充及后续任意新 Agent 模块。
 */
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import BatchCardQueryPanel from '@/components/BatchCardQueryPanel.vue'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'
import type { PublicPlanView } from '@/types/api'

const router = useRouter()
const portalStore = usePortalStore()

const selectedAgentFilter = ref<string>('ALL')
const showRechargeModal = ref<boolean>(false)
const modalAgentCode = ref<string>('')

const overview = computed(() => portalStore.overview)

const filteredPlans = computed<PublicPlanView[]>(() => {
  const all = overview.value?.plans || []
  if (selectedAgentFilter.value === 'ALL') {
    return all
  }
  return all.filter((p) => p.agentCode === selectedAgentFilter.value)
})

onMounted(async () => {
  const data = await portalStore.fetchOverview()
  if (data?.primaryAgentCode) {
    modalAgentCode.value = data.primaryAgentCode
  } else if (data?.agents?.length) {
    modalAgentCode.value = data.agents[0].agentCode
  }
})

function openBeginRechargeModal(preferredAgent?: string) {
  if (preferredAgent) {
    modalAgentCode.value = preferredAgent
  } else if (!modalAgentCode.value && overview.value?.agents?.length) {
    modalAgentCode.value = overview.value.primaryAgentCode || overview.value.agents[0].agentCode
  }
  showRechargeModal.value = true
}

function navigateToAgentRoute(routePath?: string, fallbackAgentCode?: string) {
  const agents = overview.value?.agents || []
  let resolvedRoute = routePath || ''
  if (!resolvedRoute) {
    const code = fallbackAgentCode || modalAgentCode.value || overview.value?.primaryAgentCode || ''
    const matched = agents.find((a) => a.agentCode === code)
    resolvedRoute = matched?.routePath || (code ? `${ROUTE_PATHS.RECHARGE_BASE}/${code}` : '')
  }
  showRechargeModal.value = false
  if (!resolvedRoute) return
  if (isExternalUrl(resolvedRoute)) {
    window.open(resolvedRoute, '_blank', 'noopener,noreferrer')
    return
  }
  router.push(resolvedRoute)
}

function isExternalUrl(url?: string): boolean {
  if (!url) return false
  return url.startsWith('http://') || url.startsWith('https://')
}
</script>

<template>
  <div class="portal-page">
    <!-- 顶部可选全局公告条 -->
    <div v-if="overview?.noticeBanner" class="notice-strip">
      <div class="portal-container notice-inner">
        <SvgIcon name="zap" :size="15" />
        <span>{{ overview.noticeBanner }}</span>
      </div>
    </div>

    <!-- 极简粘性顶部导航栏 -->
    <header class="site-header">
      <div class="portal-container header-inner">
        <router-link :to="ROUTE_PATHS.PORTAL_HOME" class="brand-link">
          <span class="brand-mark">S</span>
          <span class="brand-text">{{ overview?.brandName || 'StanAutoCard' }}</span>
        </router-link>

        <nav class="site-nav" aria-label="站点导航">
          <button
            v-for="agent in overview?.agents || []"
            :key="agent.agentCode"
            type="button"
            class="nav-pill"
            @click="navigateToAgentRoute(agent.routePath, agent.agentCode)"
          >
            {{ agent.agentName }}
          </button>
          <a href="#plans" class="nav-link">权益方案</a>
          <a href="#card-query" class="nav-link">卡密查询</a>
          <a
            v-for="item in overview?.navLinks || []"
            :key="`${item.label}-${item.url}`"
            :href="item.url"
            class="nav-link"
            :target="item.external ? '_blank' : undefined"
            :rel="item.external ? 'noopener noreferrer' : undefined"
          >
            <span>{{ item.label }}</span>
            <SvgIcon v-if="item.external" name="external-link" :size="13" />
          </a>
        </nav>

        <div class="header-actions">
          <a
            v-if="overview?.supportUrl"
            :href="overview.supportUrl"
            :target="isExternalUrl(overview.supportUrl) ? '_blank' : undefined"
            rel="noopener noreferrer"
            class="btn btn-outline btn-sm"
          >
            <span>联系我们</span>
          </a>
        </div>
      </div>
    </header>

    <main class="portal-main">
      <!-- 双栏瑞士网格首屏 Hero -->
      <section class="hero-section">
        <div class="portal-container hero-grid">
          <div class="hero-copy">
            <div class="eyebrow-row">
              <span class="badge">OFFICIAL AUTO RECHARGE PORTAL</span>
            </div>
            <h1 class="hero-title">
              {{ overview?.heroTitle || 'Gemini Pro / Ultra 与 GPT 会员自助代充门户' }}
            </h1>
            <p class="hero-subtitle">
              {{ overview?.heroSubtitle || '购买充值卡密后，免账号密码提交授权凭据，全自动完成官方正版订阅开通。' }}
            </p>
            <div class="hero-cta-group">
              <button
                type="button"
                class="btn btn-primary btn-lg"
                @click="openBeginRechargeModal()"
              >
                <span>立即充值</span>
                <SvgIcon name="arrow-right" :size="17" />
              </button>
              <a href="#card-query" class="btn btn-outline btn-lg">
                <SvgIcon name="search" :size="17" />
                <span>查询卡密状态</span>
              </a>
            </div>
          </div>

          <!-- 右侧极简几何状态流面板 -->
          <div class="hero-visual-card" aria-label="自助核销流程概览">
            <div class="visual-top">
              <span class="visual-title">三步免密自助核销机制</span>
              <span class="badge badge-success">系统在线</span>
            </div>

            <ol class="flow-list">
              <li class="flow-item">
                <span class="flow-index mono">01</span>
                <div>
                  <strong>验证充值卡密</strong>
                  <p>输入购买获得的卡密编码，系统自动识别所属业务与订阅档位。</p>
                </div>
              </li>
              <li class="flow-item">
                <span class="flow-index mono">02</span>
                <div>
                  <strong>提交一次性授权凭据</strong>
                  <p>无需提供账号密码，粘贴取号页 Token 或 Session 即可安全预检。</p>
                </div>
              </li>
              <li class="flow-item">
                <span class="flow-index mono">03</span>
                <div>
                  <strong>官方通道全自动开通</strong>
                  <p>实时追踪开通进度；若异常中断自动保留卡密额度，绝不吞卡。</p>
                </div>
              </li>
            </ol>

            <div v-if="overview?.agents?.length" class="agent-chips-bar">
              <button
                v-for="ag in overview.agents"
                :key="ag.agentCode"
                type="button"
                class="agent-entry-chip"
                @click="navigateToAgentRoute(ag.routePath, ag.agentCode)"
              >
                <span class="dot-online" />
                <span>{{ ag.agentName }}</span>
                <SvgIcon name="arrow-right" :size="14" />
              </button>
            </div>
          </div>
        </div>
      </section>

      <!-- 四栏快捷服务条（对标参考站充值服务导航） -->
      <nav class="service-strip-wrap" aria-label="充值服务">
        <div class="portal-container">
          <div class="service-strip">
            <a
              :href="overview?.tutorialUrl || '#plans'"
              :target="isExternalUrl(overview?.tutorialUrl) ? '_blank' : undefined"
              rel="noopener noreferrer"
              class="service-cell"
            >
              <SvgIcon name="book" :size="20" />
              <div>
                <div class="service-cell-title">使用教程</div>
                <div class="service-cell-desc">图文开通指引与注意事项</div>
              </div>
            </a>

            <a
              :href="overview?.buyCardUrl || '#plans'"
              :target="isExternalUrl(overview?.buyCardUrl) ? '_blank' : undefined"
              rel="noopener noreferrer"
              class="service-cell"
            >
              <SvgIcon name="credit-card" :size="20" />
              <div>
                <div class="service-cell-title">卡密购买</div>
                <div class="service-cell-desc">获取正版会员代充充值码</div>
              </div>
            </a>

            <a href="#card-query" class="service-cell">
              <SvgIcon name="search" :size="20" />
              <div>
                <div class="service-cell-title">卡密查询</div>
                <div class="service-cell-desc">批量核验最多 100 张卡密</div>
              </div>
            </a>

            <a
              :href="overview?.supportUrl || '#'"
              :target="isExternalUrl(overview?.supportUrl) ? '_blank' : undefined"
              rel="noopener noreferrer"
              class="service-cell"
            >
              <SvgIcon name="headphones" :size="20" />
              <div>
                <div class="service-cell-title">在线客服</div>
                <div class="service-cell-desc">人工协助与售后工单支持</div>
              </div>
            </a>
          </div>
        </div>
      </nav>

      <!-- 官方正版代充权益与套餐区 -->
      <section id="plans" class="plans-section">
        <div class="portal-container">
          <div class="section-head">
            <div>
              <h2 class="section-title">官方正版代充方案</h2>
              <p class="section-subtitle">选择对应 AI 会员方案购买卡密，或持已有卡密直接进入自助充值工作台</p>
            </div>

            <div v-if="(overview?.agents?.length || 0) > 1" class="filter-tabs" role="tablist">
              <button
                type="button"
                class="filter-tab"
                :class="{ active: selectedAgentFilter === 'ALL' }"
                @click="selectedAgentFilter = 'ALL'"
              >
                全部业务
              </button>
              <button
                v-for="ag in overview?.agents || []"
                :key="ag.agentCode"
                type="button"
                class="filter-tab"
                :class="{ active: selectedAgentFilter === ag.agentCode }"
                @click="selectedAgentFilter = ag.agentCode"
              >
                {{ ag.agentName }}
              </button>
            </div>
          </div>

          <div class="plans-grid">
            <article v-for="plan in filteredPlans" :key="plan.id" class="plan-card">
              <div class="plan-card-top">
                <div class="plan-badges">
                  <span class="badge">{{ plan.agentName }}</span>
                  <span v-if="plan.badgeText" class="badge badge-dark">{{ plan.badgeText }}</span>
                </div>
                <h3 class="plan-name">{{ plan.planName }}</h3>
                <p v-if="plan.description" class="plan-desc">{{ plan.description }}</p>
              </div>

              <ul class="plan-features" aria-label="支持的权益">
                <li v-for="(feat, fIdx) in plan.features" :key="fIdx">
                  <SvgIcon name="check" :size="16" />
                  <span>{{ feat }}</span>
                </li>
              </ul>

              <div class="plan-footer">
                <div class="plan-price tabular">{{ plan.priceText }}</div>
                <div class="plan-btn-row">
                  <button
                    type="button"
                    class="btn btn-primary"
                    style="flex: 1"
                    @click="navigateToAgentRoute(plan.agentRoutePath, plan.agentCode)"
                  >
                    <span>已有卡密去充值</span>
                  </button>
                  <a
                    :href="plan.buyUrl || overview?.buyCardUrl || '#plans'"
                    :target="isExternalUrl(plan.buyUrl || overview?.buyCardUrl) ? '_blank' : undefined"
                    rel="noopener noreferrer"
                    class="btn btn-outline"
                  >
                    <span>购买卡密</span>
                    <SvgIcon v-if="isExternalUrl(plan.buyUrl || overview?.buyCardUrl)" name="external-link" :size="14" />
                  </a>
                </div>
              </div>
            </article>
          </div>

          <p class="disclaimer-line">
            <span>{{ overview?.disclaimerText }}</span>
            <a
              v-if="overview?.featureIntroUrl && isExternalUrl(overview.featureIntroUrl)"
              :href="overview.featureIntroUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="inline-ext-link"
            >
              <span>查看官方权益说明</span>
              <SvgIcon name="external-link" :size="13" />
            </a>
          </p>
        </div>
      </section>

      <!-- 内嵌批量查卡区块 -->
      <section id="card-query" class="query-section">
        <div class="portal-container">
          <BatchCardQueryPanel :default-expanded="true" />
        </div>
      </section>
    </main>

    <!-- 极简页脚 -->
    <footer class="site-footer">
      <div class="portal-container footer-inner">
        <span>{{ overview?.footerCopyright || '© 2026 StanAutoCard · 官方正规渠道自助代充门户' }}</span>
        <span class="footer-tagline">官方渠道 · 免密安全 · 即时核销</span>
      </div>
    </footer>

    <!-- 点击「立即充值」弹出的极简引导对话框（对标 gmn.gptai.cc 模态交互） -->
    <div
      v-if="showRechargeModal"
      class="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-labelledby="recharge-dialog-title"
      @click.self="showRechargeModal = false"
    >
      <div class="modal-panel">
        <div class="dialog-head">
          <h2 id="recharge-dialog-title" class="dialog-title">会员自助充值引导</h2>
          <button
            type="button"
            class="icon-close-btn"
            aria-label="关闭"
            @click="showRechargeModal = false"
          >
            <SvgIcon name="x" :size="18" />
          </button>
        </div>

        <p class="dialog-desc">请选择您要充值的产品线，持卡密可直接进入三步自动开通流程：</p>

        <div v-if="(overview?.agents?.length || 0) > 1" class="dialog-agent-selector">
          <button
            v-for="ag in overview?.agents || []"
            :key="ag.agentCode"
            type="button"
            class="dialog-agent-option"
            :class="{ selected: modalAgentCode === ag.agentCode }"
            @click="modalAgentCode = ag.agentCode"
          >
            <strong>{{ ag.agentName }}</strong>
            <span>{{ ag.brandBadge }}</span>
          </button>
        </div>

        <div class="dialog-actions">
          <button
            type="button"
            class="btn btn-primary btn-lg"
            style="width: 100%"
            @click="navigateToAgentRoute()"
          >
            <span>已有卡密，立即充值</span>
            <SvgIcon name="arrow-right" :size="17" />
          </button>

          <a
            :href="overview?.buyCardUrl || '#plans'"
            :target="isExternalUrl(overview?.buyCardUrl) ? '_blank' : undefined"
            rel="noopener noreferrer"
            class="btn btn-outline btn-lg"
            style="width: 100%"
            @click="showRechargeModal = false"
          >
            <span>购买充值卡密</span>
            <SvgIcon v-if="isExternalUrl(overview?.buyCardUrl)" name="external-link" :size="16" />
          </a>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.portal-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: var(--color-bg);
}

.portal-container {
  width: 100%;
  max-width: var(--container-portal);
  margin: 0 auto;
  padding: 0 var(--space-6);
}

.notice-strip {
  background-color: var(--color-primary);
  color: #ffffff;
  font-size: 13px;
  padding: 8px 0;
}

.notice-inner {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}

.site-header {
  position: sticky;
  top: 0;
  z-index: 40;
  background-color: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--color-border);
}

.header-inner {
  height: 64px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-4);
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-weight: 700;
  font-size: 16px;
  letter-spacing: -0.02em;
  cursor: pointer;
}

.brand-mark {
  width: 28px;
  height: 28px;
  border-radius: var(--radius-sm);
  background-color: var(--color-primary);
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 14px;
  font-weight: 700;
}

.site-nav {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.nav-pill,
.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: var(--radius-pill);
  border: 1px solid transparent;
  background: transparent;
  font-family: var(--font-sans);
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: color var(--transition-fast), background-color var(--transition-fast);
}

.nav-pill:hover,
.nav-link:hover {
  color: var(--color-text-primary);
  background-color: var(--color-surface-muted);
}

.portal-main {
  flex: 1;
}

.hero-section {
  padding: var(--space-16) 0 var(--space-12);
}

.hero-grid {
  display: grid;
  grid-template-columns: 7fr 5fr;
  gap: var(--space-8);
  align-items: center;
}

.eyebrow-row {
  margin-bottom: var(--space-4);
}

.hero-title {
  margin: 0 0 var(--space-4);
  font-size: clamp(2rem, 3.6vw, 2.85rem);
  font-weight: 700;
  line-height: 1.15;
  letter-spacing: -0.03em;
  color: var(--color-text-primary);
}

.hero-subtitle {
  margin: 0 0 var(--space-8);
  font-size: 16px;
  line-height: 1.65;
  color: var(--color-text-secondary);
  max-width: 540px;
}

.hero-cta-group {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  flex-wrap: wrap;
}

.hero-visual-card {
  background-color: var(--color-bg-subtle);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  padding: var(--space-6);
}

.visual-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-border);
  margin-bottom: var(--space-4);
}

.visual-title {
  font-size: 14px;
  font-weight: 600;
}

.flow-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.flow-item {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
}

.flow-index {
  width: 28px;
  height: 28px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--color-border);
  background-color: var(--color-bg);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 600;
  flex-shrink: 0;
}

.flow-item strong {
  display: block;
  font-size: 14px;
  margin-bottom: 2px;
}

.flow-item p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.agent-chips-bar {
  margin-top: var(--space-6);
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border);
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
}

.agent-entry-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 7px 12px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: border-color var(--transition-fast);
}

.agent-entry-chip:hover {
  border-color: var(--color-border-strong);
}

.dot-online {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background-color: var(--color-success);
}

.service-strip-wrap {
  padding-bottom: var(--space-12);
}

.service-strip {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
  background-color: var(--color-bg);
}

.service-cell {
  display: flex;
  align-items: flex-start;
  gap: var(--space-3);
  padding: var(--space-6);
  border-right: 1px solid var(--color-border);
  cursor: pointer;
  transition: background-color var(--transition-fast);
}

.service-cell:last-child {
  border-right: none;
}

.service-cell:hover {
  background-color: var(--color-bg-subtle);
}

.service-cell-title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 2px;
}

.service-cell-desc {
  font-size: 13px;
  color: var(--color-text-muted);
}

.plans-section {
  padding: var(--space-12) 0;
  background-color: var(--color-bg-subtle);
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: var(--space-4);
  margin-bottom: var(--space-8);
  flex-wrap: wrap;
}

.section-title {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.02em;
}

.section-subtitle {
  margin: 0;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.filter-tabs {
  display: inline-flex;
  padding: 4px;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  gap: 4px;
}

.filter-tab {
  padding: 6px 14px;
  border-radius: var(--radius-sm);
  border: none;
  background: transparent;
  font-family: var(--font-sans);
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

.filter-tab.active {
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  font-weight: 600;
}

.plans-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: var(--space-6);
}

.plan-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  transition: border-color var(--transition-fast);
}

.plan-card:hover {
  border-color: var(--color-border-strong);
}

.plan-badges {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 14px;
}

.plan-name {
  margin: 0 0 8px;
  font-size: 18px;
  font-weight: 600;
}

.plan-desc {
  margin: 0 0 18px;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.plan-features {
  list-style: none;
  margin: 0 0 var(--space-6);
  padding: var(--space-4) 0;
  border-top: 1px solid var(--color-border);
  border-bottom: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 14px;
  color: var(--color-text-secondary);
}

.plan-features li {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.plan-price {
  font-size: 24px;
  font-weight: 700;
  letter-spacing: -0.02em;
  margin-bottom: 14px;
}

.plan-btn-row {
  display: flex;
  gap: 10px;
}

.disclaimer-line {
  margin: var(--space-6) 0 0;
  font-size: 13px;
  color: var(--color-text-muted);
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.inline-ext-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-primary);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.query-section {
  padding: var(--space-12) 0;
}

.site-footer {
  border-top: 1px solid var(--color-border);
  padding: var(--space-6) 0;
  font-size: 13px;
  color: var(--color-text-muted);
}

.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-3);
}

.dialog-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.dialog-title {
  margin: 0;
  font-size: 19px;
  font-weight: 700;
}

.icon-close-btn {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background: var(--color-bg);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.dialog-desc {
  margin: 0 0 var(--space-4);
  font-size: 14px;
  color: var(--color-text-secondary);
}

.dialog-agent-selector {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(160px, 1fr));
  gap: 10px;
  margin-bottom: var(--space-6);
}

.dialog-agent-option {
  padding: 12px 14px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background-color: var(--color-bg);
  text-align: left;
  cursor: pointer;
  transition: border-color var(--transition-fast), background-color var(--transition-fast);
}

.dialog-agent-option strong {
  display: block;
  font-size: 14px;
  margin-bottom: 2px;
}

.dialog-agent-option span {
  font-size: 12px;
  color: var(--color-text-muted);
}

.dialog-agent-option.selected {
  border-color: var(--color-border-strong);
  background-color: var(--color-bg-subtle);
}

.dialog-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

@media (max-width: 900px) {
  .hero-grid {
    grid-template-columns: 1fr;
  }
  .service-strip {
    grid-template-columns: repeat(2, 1fr);
  }
  .service-cell:nth-child(2) {
    border-right: none;
  }
  .service-cell:nth-child(1),
  .service-cell:nth-child(2) {
    border-bottom: 1px solid var(--color-border);
  }
}

@media (max-width: 600px) {
  .site-nav {
    display: none;
  }
  .service-strip {
    grid-template-columns: 1fr;
  }
  .service-cell {
    border-right: none;
    border-bottom: 1px solid var(--color-border);
  }
  .service-cell:last-child {
    border-bottom: none;
  }
}
</style>
