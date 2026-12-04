<script setup lang="ts">
/**
 * 管理后台极简登录页（归属独立管理与回调端口）。
 */
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import { ROUTE_PATHS } from '@/constants/uiConstants'
import { useAdminAuthStore } from '@/stores/adminAuthStore'

const router = useRouter()
const authStore = useAdminAuthStore()

const username = ref<string>('admin')
const password = ref<string>('')
const submitting = ref<boolean>(false)
const errorMessage = ref<string>('')

async function handleLogin() {
  errorMessage.value = ''
  submitting.value = true
  try {
    await authStore.login(username.value.trim(), password.value)
    router.push(ROUTE_PATHS.ADMIN_DASHBOARD)
  } catch (err) {
    errorMessage.value = err instanceof Error ? err.message : '登录失败'
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="login-shell">
    <div class="login-card">
      <div class="login-brand">
        <span class="brand-box">S</span>
        <div>
          <h1>StanAutoCard 管理后台</h1>
          <p>卡密仓库 · 多业务 Agent 通道 · 核销审计</p>
        </div>
      </div>

      <form @submit.prevent="handleLogin">
        <div class="form-row">
          <label class="field-label" for="adminUser">管理员账号</label>
          <input
            id="adminUser"
            v-model="username"
            type="text"
            required
            autocomplete="username"
            class="input-control"
            placeholder="请输入管理员账号"
          />
        </div>

        <div class="form-row">
          <label class="field-label" for="adminPwd">登录密码</label>
          <input
            id="adminPwd"
            v-model="password"
            type="password"
            required
            autocomplete="current-password"
            class="input-control"
            placeholder="请输入管理员密码"
          />
        </div>

        <div v-if="errorMessage" class="alert-banner alert-error" style="margin-bottom: 16px">
          <SvgIcon name="alert-circle" :size="17" />
          <span>{{ errorMessage }}</span>
        </div>

        <button
          type="submit"
          class="btn btn-primary btn-lg"
          style="width: 100%"
          :disabled="submitting"
        >
          <SvgIcon name="lock" :size="16" />
          <span>{{ submitting ? '正在验证身份...' : '安全登录' }}</span>
        </button>
      </form>
    </div>
  </div>
</template>

<style scoped>
.login-shell {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-4);
  background-color: var(--color-bg-subtle);
}

.login-card {
  width: 100%;
  max-width: 420px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  padding: var(--space-8);
}

.login-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: var(--space-6);
}

.brand-box {
  width: 38px;
  height: 38px;
  border-radius: var(--radius-md);
  background-color: var(--color-primary);
  color: #ffffff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: 700;
}

.login-brand h1 {
  margin: 0;
  font-size: 18px;
  font-weight: 700;
}

.login-brand p {
  margin: 2px 0 0;
  font-size: 13px;
  color: var(--color-text-muted);
}

.form-row {
  margin-bottom: 16px;
}
</style>
