<script setup lang="ts">
/**
 * 管理后台主框架布局组件。
 * 包含左侧固定极简导航栏、主工作区以及首次登录强制修改初始密码安全拦截弹窗。
 */
import { computed, ref } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import { ROUTE_PATHS, UI_THRESHOLDS } from '@/constants/uiConstants'
import { useAdminAuthStore } from '@/stores/adminAuthStore'

const route = useRoute()
const router = useRouter()
const authStore = useAdminAuthStore()

const showManualPwdModal = ref<boolean>(false)
const oldPassword = ref<string>('')
const newPassword = ref<string>('')
const confirmPassword = ref<string>('')
const pwdSaving = ref<boolean>(false)
const pwdError = ref<string>('')

const navItems = [
  { path: ROUTE_PATHS.ADMIN_DASHBOARD, label: '概览仪表盘', icon: 'grid' },
  { path: ROUTE_PATHS.ADMIN_PLANS, label: '套餐档位管理', icon: 'layers' },
  { path: ROUTE_PATHS.ADMIN_CARDS, label: '卡密仓库管理', icon: 'key' },
  { path: ROUTE_PATHS.ADMIN_TASKS, label: '代充任务审计', icon: 'activity' },
  { path: ROUTE_PATHS.ADMIN_AGENTS, label: 'Agent 通道配置', icon: 'cpu' },
  { path: ROUTE_PATHS.ADMIN_SETTINGS, label: '门户站点设置', icon: 'settings' }
]

const showPasswordModal = computed(
  () => authStore.mustChangePassword || showManualPwdModal.value
)

function openPasswordModal() {
  oldPassword.value = ''
  newPassword.value = ''
  confirmPassword.value = ''
  pwdError.value = ''
  showManualPwdModal.value = true
}

async function handleSavePassword() {
  pwdError.value = ''
  if (newPassword.value.length < UI_THRESHOLDS.MIN_ADMIN_PASSWORD_LEN) {
    pwdError.value = `新密码长度不能少于 ${UI_THRESHOLDS.MIN_ADMIN_PASSWORD_LEN} 位`
    return
  }
  if (newPassword.value !== confirmPassword.value) {
    pwdError.value = '两次输入的新密码不一致'
    return
  }

  pwdSaving.value = true
  try {
    await authStore.changePassword(oldPassword.value, newPassword.value)
    showManualPwdModal.value = false
    oldPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
    window.location.reload()
  } catch (err) {
    pwdError.value = err instanceof Error ? err.message : '修改密码失败'
  } finally {
    pwdSaving.value = false
  }
}

function handleLogout() {
  authStore.logout()
  router.push(ROUTE_PATHS.ADMIN_LOGIN)
}
</script>

<template>
  <div class="admin-shell">
    <!-- 左侧固定极简侧边导航 -->
    <aside class="admin-sidebar">
      <div class="sidebar-brand">
        <span class="brand-badge">S</span>
        <div>
          <strong>StanAutoCard</strong>
          <span>管理与回调控制台</span>
        </div>
      </div>

      <nav class="sidebar-nav" aria-label="后台功能菜单">
        <router-link
          v-for="item in navItems"
          :key="item.path"
          :to="item.path"
          class="sidebar-link"
          :class="{ active: route.path === item.path }"
        >
          <SvgIcon :name="item.icon" :size="17" />
          <span>{{ item.label }}</span>
        </router-link>
      </nav>

      <div class="sidebar-footer">
        <div class="admin-user-row">
          <span class="mono">{{ authStore.username || 'admin' }}</span>
          <button type="button" class="text-action-btn" @click="openPasswordModal">改密</button>
        </div>
        <button type="button" class="btn btn-outline btn-sm" style="width: 100%" @click="handleLogout">
          <SvgIcon name="log-out" :size="14" />
          <span>退出登录</span>
        </button>
      </div>
    </aside>

    <!-- 右侧主业务内容区 -->
    <main class="admin-workspace">
      <div class="workspace-inner">
        <RouterView v-if="!authStore.mustChangePassword" />
      </div>
    </main>

    <!-- 首次登录强制改密 / 主动改密模态框 -->
    <div v-if="showPasswordModal" class="modal-backdrop" role="dialog" aria-modal="true">
      <div class="modal-panel">
        <div class="pwd-head">
          <h2>{{ authStore.mustChangePassword ? '首次登录安全改密' : '修改管理员登录密码' }}</h2>
          <button
            v-if="!authStore.mustChangePassword"
            type="button"
            class="btn btn-outline btn-sm"
            @click="showManualPwdModal = false"
          >
            取消
          </button>
        </div>

        <div v-if="authStore.mustChangePassword" class="alert-banner alert-warning" style="margin-bottom: 16px">
          <SvgIcon name="shield" :size="18" />
          <span>为保障生产安全，首次使用初始密码登录后必须先设置不少于 12 位的新密码。</span>
        </div>

        <form @submit.prevent="handleSavePassword">
          <div class="pwd-row">
            <label class="field-label">当前旧密码</label>
            <input v-model="oldPassword" type="password" required class="input-control" placeholder="请输入当前旧密码" />
          </div>
          <div class="pwd-row">
            <label class="field-label">新管理员密码（至少 12 位）</label>
            <input v-model="newPassword" type="password" required minlength="12" class="input-control" placeholder="请设置高强度新密码" />
          </div>
          <div class="pwd-row">
            <label class="field-label">确认新密码</label>
            <input v-model="confirmPassword" type="password" required minlength="12" class="input-control" placeholder="请再次输入新密码" />
          </div>

          <div v-if="pwdError" class="alert-banner alert-error" style="margin-bottom: 14px">
            <SvgIcon name="alert-circle" :size="17" />
            <span>{{ pwdError }}</span>
          </div>

          <button type="submit" class="btn btn-primary btn-lg" style="width: 100%" :disabled="pwdSaving">
            <span>{{ pwdSaving ? '正在更新安全凭据...' : '确认修改并更新令牌' }}</span>
          </button>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-shell {
  min-height: 100vh;
  display: flex;
  background-color: var(--color-bg-subtle);
}

.admin-sidebar {
  width: 236px;
  flex-shrink: 0;
  background-color: var(--color-bg);
  border-right: 1px solid var(--color-border);
  display: flex;
  flex-direction: column;
  padding: var(--space-4);
  position: sticky;
  top: 0;
  height: 100vh;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px var(--space-4);
  border-bottom: 1px solid var(--color-border);
  margin-bottom: var(--space-4);
}

.brand-badge {
  width: 30px;
  height: 30px;
  border-radius: var(--radius-sm);
  background-color: var(--color-primary);
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
}

.sidebar-brand strong {
  display: block;
  font-size: 14px;
}

.sidebar-brand span {
  font-size: 12px;
  color: var(--color-text-muted);
}

.sidebar-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.sidebar-link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 12px;
  border-radius: var(--radius-md);
  font-size: 14px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

.sidebar-link:hover {
  background-color: var(--color-bg-subtle);
  color: var(--color-text-primary);
}

.sidebar-link.active {
  background-color: var(--color-primary);
  color: #ffffff;
}

.sidebar-footer {
  border-top: 1px solid var(--color-border);
  padding-top: 14px;
}

.admin-user-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 10px;
}

.text-action-btn {
  border: none;
  background: transparent;
  color: var(--color-accent);
  font-size: 12px;
  cursor: pointer;
  text-decoration: underline;
}

.admin-workspace {
  flex: 1;
  min-width: 0;
  padding: var(--space-8);
}

.workspace-inner {
  max-width: var(--container-admin);
  margin: 0 auto;
}

.pwd-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.pwd-head h2 {
  margin: 0;
  font-size: 18px;
}

.pwd-row {
  margin-bottom: 14px;
}

@media (max-width: 860px) {
  .admin-shell {
    flex-direction: column;
  }
  .admin-sidebar {
    width: 100%;
    height: auto;
    position: static;
    border-right: none;
    border-bottom: 1px solid var(--color-border);
  }
  .sidebar-nav {
    flex-direction: row;
    flex-wrap: wrap;
  }
  .admin-workspace {
    padding: var(--space-4);
  }
}
</style>
