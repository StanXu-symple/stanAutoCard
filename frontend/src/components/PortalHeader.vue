<script setup lang="ts">
/**
 * 公共门户与教程页面复用的极简粘性顶部导航栏组件。
 * 包含顶部可选公告条、品牌标识、动态 Agent 入口、锚点导航、内置「教程合集」下拉子菜单及移动端折叠菜单。
 */
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import {
  ROUTE_PATHS,
  TUTORIAL_MENU_ITEMS,
  TUTORIAL_MENU_LABEL
} from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'

const route = useRoute()
const router = useRouter()
const portalStore = usePortalStore()

const tutorialMenuOpen = ref<boolean>(false)
const mobileMenuOpen = ref<boolean>(false)
const dropdownRef = ref<HTMLElement | null>(null)
let hoverCloseTimer: number | null = null

const overview = computed(() => portalStore.overview)
const isTutorialRoute = computed(() => route.path.startsWith(ROUTE_PATHS.TUTORIALS_BASE))

onMounted(() => {
  // 容错拉取门户概览数据，确保直达教程页时即使接口异常也不影响页面正常渲染
  portalStore.fetchOverview().catch(() => undefined)
  document.addEventListener('click', handleDocumentClick)
  document.addEventListener('keydown', handleKeydown)
})

onBeforeUnmount(() => {
  clearHoverTimer()
  document.removeEventListener('click', handleDocumentClick)
  document.removeEventListener('keydown', handleKeydown)
})

watch(
  () => route.fullPath,
  () => {
    tutorialMenuOpen.value = false
    mobileMenuOpen.value = false
  }
)

function clearHoverTimer() {
  if (hoverCloseTimer !== null) {
    window.clearTimeout(hoverCloseTimer)
    hoverCloseTimer = null
  }
}

function handleDropdownMouseEnter() {
  clearHoverTimer()
  tutorialMenuOpen.value = true
}

function handleDropdownMouseLeave() {
  clearHoverTimer()
  hoverCloseTimer = window.setTimeout(() => {
    tutorialMenuOpen.value = false
  }, 160)
}

function toggleTutorialMenu() {
  clearHoverTimer()
  tutorialMenuOpen.value = !tutorialMenuOpen.value
}

function handleDocumentClick(event: MouseEvent) {
  if (!tutorialMenuOpen.value) return
  const target = event.target as Node | null
  if (dropdownRef.value && target && !dropdownRef.value.contains(target)) {
    tutorialMenuOpen.value = false
  }
}

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    tutorialMenuOpen.value = false
    mobileMenuOpen.value = false
  }
}

function isExternalUrl(url?: string): boolean {
  if (!url) return false
  return url.startsWith('http://') || url.startsWith('https://')
}

function navigateToAgentRoute(routePath?: string, agentCode?: string) {
  mobileMenuOpen.value = false
  tutorialMenuOpen.value = false
  const resolvedRoute = routePath || (agentCode ? `${ROUTE_PATHS.RECHARGE_BASE}/${agentCode}` : '')
  if (!resolvedRoute) return
  if (isExternalUrl(resolvedRoute)) {
    window.open(resolvedRoute, '_blank', 'noopener,noreferrer')
    return
  }
  router.push(resolvedRoute)
}

function isAgentActive(routePath?: string, agentCode?: string): boolean {
  if (routePath && route.path === routePath) return true
  if (agentCode && route.path === `${ROUTE_PATHS.RECHARGE_BASE}/${agentCode}`) return true
  return false
}
</script>

<template>
  <div class="portal-header-wrapper">
    <!-- 顶部可选全局公告条 -->
    <div v-if="overview?.noticeBanner" class="notice-strip">
      <div class="header-container notice-inner">
        <SvgIcon name="zap" :size="15" />
        <span>{{ overview.noticeBanner }}</span>
      </div>
    </div>

    <!-- 极简粘性顶部导航栏 -->
    <header class="site-header">
      <div class="header-container header-inner">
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
            :class="{ active: isAgentActive(agent.routePath, agent.agentCode) }"
            @click="navigateToAgentRoute(agent.routePath, agent.agentCode)"
          >
            {{ agent.agentName }}
          </button>

          <router-link
            :to="{ path: ROUTE_PATHS.PORTAL_HOME, hash: '#plans' }"
            class="nav-link"
          >
            权益方案
          </router-link>

          <router-link
            :to="{ path: ROUTE_PATHS.PORTAL_HOME, hash: '#card-query' }"
            class="nav-link"
          >
            卡密查询
          </router-link>

          <!-- 教程合集下拉菜单 -->
          <div
            ref="dropdownRef"
            class="nav-dropdown"
            @mouseenter="handleDropdownMouseEnter"
            @mouseleave="handleDropdownMouseLeave"
          >
            <button
              type="button"
              class="nav-pill dropdown-trigger"
              :class="{ active: isTutorialRoute || tutorialMenuOpen }"
              aria-haspopup="menu"
              :aria-expanded="tutorialMenuOpen"
              @click="toggleTutorialMenu"
            >
              <SvgIcon name="book" :size="15" />
              <span>{{ TUTORIAL_MENU_LABEL }}</span>
              <SvgIcon
                name="chevron-down"
                :size="14"
                class="dropdown-chevron"
                :class="{ rotated: tutorialMenuOpen }"
              />
            </button>

            <div
              v-if="tutorialMenuOpen"
              class="dropdown-menu"
              role="menu"
              :aria-label="TUTORIAL_MENU_LABEL"
            >
              <router-link
                v-for="item in TUTORIAL_MENU_ITEMS"
                :key="item.key"
                :to="item.path"
                class="dropdown-item"
                :class="{ active: route.path === item.path }"
                role="menuitem"
                @click="tutorialMenuOpen = false"
              >
                <span class="dropdown-item-icon">
                  <SvgIcon :name="item.icon" :size="16" />
                </span>
                <span class="dropdown-item-body">
                  <strong class="dropdown-item-title">{{ item.title }}</strong>
                  <span class="dropdown-item-desc">{{ item.description }}</span>
                </span>
                <SvgIcon
                  v-if="route.path === item.path"
                  name="check"
                  :size="15"
                  class="dropdown-item-check"
                />
              </router-link>
            </div>
          </div>

          <template v-for="item in overview?.navLinks || []" :key="`${item.label}-${item.url}`">
            <a
              v-if="item.external || isExternalUrl(item.url)"
              :href="item.url"
              class="nav-link"
              target="_blank"
              rel="noopener noreferrer"
            >
              <span>{{ item.label }}</span>
              <SvgIcon name="external-link" :size="13" />
            </a>
            <router-link v-else :to="item.url" class="nav-link">
              <span>{{ item.label }}</span>
            </router-link>
          </template>
        </nav>

        <div class="header-actions">
          <a
            v-if="overview?.supportUrl"
            :href="overview.supportUrl"
            :target="isExternalUrl(overview.supportUrl) ? '_blank' : undefined"
            rel="noopener noreferrer"
            class="btn btn-outline btn-sm desktop-support-btn"
          >
            <span>联系我们</span>
          </a>

          <button
            type="button"
            class="mobile-menu-btn"
            :aria-label="mobileMenuOpen ? '关闭导航菜单' : '打开导航菜单'"
            :aria-expanded="mobileMenuOpen"
            @click="mobileMenuOpen = !mobileMenuOpen"
          >
            <SvgIcon :name="mobileMenuOpen ? 'x' : 'menu'" :size="18" />
          </button>
        </div>
      </div>

      <!-- 移动端折叠导航抽屉 -->
      <div v-if="mobileMenuOpen" class="mobile-drawer" role="navigation" aria-label="移动端导航">
        <div class="header-container mobile-drawer-inner">
          <div v-if="overview?.agents?.length" class="mobile-group">
            <div class="mobile-group-label">自助代充</div>
            <button
              v-for="agent in overview.agents"
              :key="agent.agentCode"
              type="button"
              class="mobile-nav-item"
              :class="{ active: isAgentActive(agent.routePath, agent.agentCode) }"
              @click="navigateToAgentRoute(agent.routePath, agent.agentCode)"
            >
              <span>{{ agent.agentName }}</span>
              <SvgIcon name="arrow-right" :size="15" />
            </button>
          </div>

          <div class="mobile-group">
            <div class="mobile-group-label">{{ TUTORIAL_MENU_LABEL }}</div>
            <router-link
              v-for="item in TUTORIAL_MENU_ITEMS"
              :key="item.key"
              :to="item.path"
              class="mobile-nav-item"
              :class="{ active: route.path === item.path }"
              @click="mobileMenuOpen = false"
            >
              <span class="mobile-tutorial-left">
                <SvgIcon :name="item.icon" :size="16" />
                <span>
                  <strong>{{ item.title }}</strong>
                  <small>{{ item.description }}</small>
                </span>
              </span>
              <SvgIcon name="arrow-right" :size="15" />
            </router-link>
          </div>

          <div class="mobile-group">
            <div class="mobile-group-label">门户导航</div>
            <router-link
              :to="{ path: ROUTE_PATHS.PORTAL_HOME, hash: '#plans' }"
              class="mobile-nav-item"
              @click="mobileMenuOpen = false"
            >
              <span>权益方案</span>
              <SvgIcon name="arrow-right" :size="15" />
            </router-link>
            <router-link
              :to="{ path: ROUTE_PATHS.PORTAL_HOME, hash: '#card-query' }"
              class="mobile-nav-item"
              @click="mobileMenuOpen = false"
            >
              <span>卡密查询</span>
              <SvgIcon name="arrow-right" :size="15" />
            </router-link>
            <a
              v-if="overview?.supportUrl"
              :href="overview.supportUrl"
              :target="isExternalUrl(overview.supportUrl) ? '_blank' : undefined"
              rel="noopener noreferrer"
              class="mobile-nav-item"
              @click="mobileMenuOpen = false"
            >
              <span>联系我们</span>
              <SvgIcon name="external-link" :size="14" />
            </a>
          </div>
        </div>
      </div>
    </header>
  </div>
</template>

<style scoped>
.portal-header-wrapper {
  position: sticky;
  top: 0;
  z-index: 40;
}

.header-container {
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
  background-color: rgba(255, 255, 255, 0.94);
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
  flex-shrink: 0;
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
  gap: 4px;
  flex-wrap: wrap;
}

.nav-pill,
.nav-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 6px 12px;
  border-radius: var(--radius-pill);
  border: 1px solid transparent;
  background: transparent;
  font-family: var(--font-sans);
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: color var(--transition-fast), background-color var(--transition-fast),
    border-color var(--transition-fast);
  white-space: nowrap;
}

.nav-pill:hover,
.nav-link:hover,
.nav-pill.active,
.nav-link.active {
  color: var(--color-text-primary);
  background-color: var(--color-surface-muted);
}

.nav-pill.active {
  font-weight: 600;
}

.nav-dropdown {
  position: relative;
}

.dropdown-chevron {
  transition: transform var(--transition-fast);
}

.dropdown-chevron.rotated {
  transform: rotate(180deg);
}

.dropdown-menu {
  position: absolute;
  top: calc(100% + 8px);
  left: 0;
  min-width: 300px;
  padding: 6px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-overlay);
  display: flex;
  flex-direction: column;
  gap: 2px;
  z-index: 60;
}

/* 顶部隐形悬停桥接层，避免鼠标移入下拉面板间隙时误关闭 */
.dropdown-menu::before {
  content: '';
  position: absolute;
  top: -10px;
  left: 0;
  right: 0;
  height: 10px;
}

.dropdown-item {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 10px 12px;
  border-radius: var(--radius-md);
  color: var(--color-text-primary);
  cursor: pointer;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.dropdown-item:hover {
  background-color: var(--color-bg-subtle);
}

.dropdown-item.active {
  background-color: var(--color-surface-muted);
}

.dropdown-item-icon {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 1px;
}

.dropdown-item.active .dropdown-item-icon {
  background-color: var(--color-primary);
  border-color: var(--color-primary);
  color: #ffffff;
}

.dropdown-item-body {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}

.dropdown-item-title {
  font-size: 14px;
  font-weight: 600;
  line-height: 1.3;
  color: var(--color-text-primary);
}

.dropdown-item-desc {
  font-size: 12px;
  line-height: 1.45;
  color: var(--color-text-muted);
}

.dropdown-item-check {
  color: var(--color-text-primary);
  margin-top: 4px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  flex-shrink: 0;
}

.mobile-menu-btn {
  display: none;
  width: 36px;
  height: 36px;
  border-radius: var(--radius-md);
  border: 1px solid var(--color-border);
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.mobile-menu-btn:hover {
  background-color: var(--color-bg-subtle);
  border-color: var(--color-text-secondary);
}

.mobile-drawer {
  border-top: 1px solid var(--color-border);
  background-color: var(--color-bg);
  max-height: calc(100vh - 64px);
  overflow-y: auto;
}

.mobile-drawer-inner {
  padding-top: var(--space-4);
  padding-bottom: var(--space-6);
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.mobile-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.mobile-group-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--color-text-muted);
  padding: 0 8px 4px;
  letter-spacing: 0.02em;
}

.mobile-nav-item {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 12px;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
  background: transparent;
  font-family: var(--font-sans);
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-primary);
  text-align: left;
  cursor: pointer;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.mobile-nav-item:hover {
  background-color: var(--color-bg-subtle);
}

.mobile-nav-item.active {
  background-color: var(--color-surface-muted);
  border-color: var(--color-border);
  font-weight: 600;
}

.mobile-tutorial-left {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

.mobile-tutorial-left strong {
  display: block;
  font-size: 14px;
  font-weight: 600;
}

.mobile-tutorial-left small {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
  font-weight: 400;
}

@media (max-width: 768px) {
  .header-container {
    padding: 0 var(--space-4);
  }
  .site-nav {
    display: none;
  }
  .desktop-support-btn {
    display: none;
  }
  .mobile-menu-btn {
    display: inline-flex;
  }
}
</style>
