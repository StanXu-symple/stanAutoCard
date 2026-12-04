<script setup lang="ts">
/**
 * 管理后台 Agent 模块与加密上游通道配置视图。
 * 自动列出后端 RechargeAgentManager 注册发现的全部代充业务模块。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import type { AdminAgentConfigView } from '@/types/api'
import { httpRequest } from '@/utils/http'

const agents = ref<AdminAgentConfigView[]>([])
const selectedAgent = ref<AdminAgentConfigView | null>(null)
const saving = ref<boolean>(false)
const feedbackMsg = ref<string>('')
const errorMsg = ref<string>('')

const editForm = reactive({
  enabled: true,
  driverMode: 'SANDBOX' as 'SANDBOX' | 'HTTP_REMOTE',
  upstreamApiUrl: '',
  newApiKey: '',
  clearApiKey: false,
  newCallbackSecret: '',
  clearCallbackSecret: false,
  tokenGuideUrl: '',
  howToRecharge: '',
  howToGetToken: '',
  estimatedDuration: '',
  timeoutSeconds: 60,
  sandboxStepDelayMs: 350,
  sortOrder: 10
})

async function loadAgents() {
  errorMsg.value = ''
  try {
    const list = await httpRequest<AdminAgentConfigView[]>(API_ENDPOINTS.ADMIN_AGENTS)
    agents.value = list
    if (list.length > 0) {
      const currentCode = selectedAgent.value?.agentCode || list[0].agentCode
      const matched = list.find((a) => a.agentCode === currentCode) || list[0]
      selectAgent(matched)
    }
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '读取 Agent 模块列表失败'
  }
}

function selectAgent(ag: AdminAgentConfigView) {
  selectedAgent.value = ag
  feedbackMsg.value = ''
  editForm.enabled = ag.enabled
  editForm.driverMode = ag.driverMode
  editForm.upstreamApiUrl = ag.upstreamApiUrl || ''
  editForm.newApiKey = ''
  editForm.clearApiKey = false
  editForm.newCallbackSecret = ''
  editForm.clearCallbackSecret = false
  editForm.tokenGuideUrl = ag.tokenGuideUrl || ''
  editForm.howToRecharge = ag.howToRecharge || ''
  editForm.howToGetToken = ag.howToGetToken || ''
  editForm.estimatedDuration = ag.estimatedDuration || ''
  editForm.timeoutSeconds = ag.timeoutSeconds || 60
  editForm.sandboxStepDelayMs = ag.sandboxStepDelayMs ?? 350
  editForm.sortOrder = ag.sortOrder || 10
}

onMounted(loadAgents)

async function handleSaveConfig() {
  if (!selectedAgent.value) return
  saving.value = true
  errorMsg.value = ''
  feedbackMsg.value = ''
  try {
    const updated = await httpRequest<AdminAgentConfigView>(
      `${API_ENDPOINTS.ADMIN_AGENTS}/${selectedAgent.value.agentCode}/config`,
      {
        method: 'PUT',
        body: JSON.stringify(editForm)
      }
    )
    feedbackMsg.value = `模块 [${updated.agentName}] 通道配置已加密保存生效`
    await loadAgents()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '保存通道配置失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>Agent 模块与上游通道配置</h1>
        <p>统一管理各独立代充模块的门户展示开关、沙箱/远程 HTTP 驱动切换与 AES-256-GCM 加密密钥</p>
      </div>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>
    <div v-if="feedbackMsg" class="alert-banner alert-success" style="margin-bottom: 16px">
      <SvgIcon name="check" :size="17" />
      <span>{{ feedbackMsg }}</span>
    </div>

    <div class="agent-split-layout">
      <!-- 左侧已注册模块列表 -->
      <div class="module-list">
        <button
          v-for="ag in agents"
          :key="ag.agentCode"
          type="button"
          class="module-card"
          :class="{ active: selectedAgent?.agentCode === ag.agentCode }"
          @click="selectAgent(ag)"
        >
          <div class="module-card-top">
            <strong>{{ ag.agentName }}</strong>
            <span class="badge" :class="ag.enabled ? 'badge-success' : ''">{{ ag.enabled ? '启用' : '停用' }}</span>
          </div>
          <div class="mono sub-line">编码: {{ ag.agentCode }} · {{ ag.driverModeLabel }}</div>
        </button>
      </div>

      <!-- 右侧通道编辑表单 -->
      <form v-if="selectedAgent" class="config-form-box" @submit.prevent="handleSaveConfig">
        <div class="cfg-head">
          <div>
            <h2>{{ selectedAgent.agentName }}（{{ selectedAgent.brandBadge }}）</h2>
            <p class="mono sub-line">
              异步回调路径（归属管理与回调端口）：/api/callback/agent/{{ selectedAgent.agentCode }}
            </p>
          </div>
          <label class="switch-row">
            <input v-model="editForm.enabled" type="checkbox" />
            <span>在门户开放该业务</span>
          </label>
        </div>

        <div class="two-col">
          <div>
            <label class="field-label">执行驱动模式</label>
            <select v-model="editForm.driverMode" class="select-control">
              <option value="SANDBOX">SANDBOX（内置全链路沙箱模拟驱动）</option>
              <option value="HTTP_REMOTE">HTTP_REMOTE（调用外部真实 HTTP 代充接口）</option>
            </select>
          </div>
          <div>
            <label class="field-label">门户排序权重</label>
            <input v-model.number="editForm.sortOrder" type="number" class="input-control" />
          </div>
        </div>

        <div class="form-block">
          <label class="field-label">远程 HTTP 上游代充 API 地址（HTTP_REMOTE 模式下必填）</label>
          <input
            v-model="editForm.upstreamApiUrl"
            class="input-control mono"
            placeholder="https://your-upstream-gateway.example.com/api/v1/recharge"
          />
        </div>

        <div class="two-col">
          <div>
            <label class="field-label">
              上游 API Bearer 密钥
              <span v-if="selectedAgent.apiKeyConfigured" class="ok-hint">（已加密存储，留空保持不变）</span>
            </label>
            <input
              v-model="editForm.newApiKey"
              type="password"
              class="input-control mono"
              :placeholder="selectedAgent.apiKeyMask || '输入新密钥将使用 AES-256-GCM 加密存储'"
            />
          </div>
          <div>
            <label class="field-label">
              异步回调验签密钥（X-Agent-Callback-Secret）
              <span v-if="selectedAgent.callbackSecretConfigured" class="ok-hint">（已加密存储）</span>
            </label>
            <input
              v-model="editForm.newCallbackSecret"
              type="password"
              class="input-control mono"
              :placeholder="selectedAgent.callbackSecretMask || '选填，留空不重置'"
            />
          </div>
        </div>

        <div class="form-block">
          <label class="field-label">前台工作台「取号 / 获取凭据页面」指引链接</label>
          <input v-model="editForm.tokenGuideUrl" class="input-control mono" />
        </div>

        <div class="form-block">
          <label class="field-label">「如何充值？」说明文案</label>
          <textarea v-model="editForm.howToRecharge" rows="2" class="textarea-control" />
        </div>

        <div class="form-block">
          <label class="field-label">「如何获取凭据？」说明文案</label>
          <textarea v-model="editForm.howToGetToken" rows="2" class="textarea-control" />
        </div>

        <div class="two-col">
          <div>
            <label class="field-label">预计耗时提示文案</label>
            <input v-model="editForm.estimatedDuration" class="input-control" />
          </div>
          <div>
            <label class="field-label">远程请求超时（秒）</label>
            <input v-model.number="editForm.timeoutSeconds" type="number" min="5" max="300" class="input-control" />
          </div>
        </div>

        <div style="text-align: right; margin-top: 18px">
          <button type="submit" class="btn btn-primary btn-lg" :disabled="saving">
            <span>{{ saving ? '正在加密保存...' : '保存当前模块配置' }}</span>
          </button>
        </div>
      </form>
    </div>
  </div>
</template>

<style scoped>
.page-head {
  margin-bottom: var(--space-6);
}
.page-head h1 {
  margin: 0 0 4px;
  font-size: 22px;
}
.page-head p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}
.agent-split-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: var(--space-6);
  align-items: start;
}
.module-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.module-card {
  padding: 14px 16px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  text-align: left;
  cursor: pointer;
  transition: border-color var(--transition-fast);
}
.module-card.active {
  border-color: var(--color-border-strong);
}
.module-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}
.config-form-box {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
}
.cfg-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--color-border);
  margin-bottom: 18px;
  flex-wrap: wrap;
}
.cfg-head h2 {
  margin: 0 0 4px;
  font-size: 18px;
}
.switch-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
}
.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  margin-bottom: 14px;
}
.form-block {
  margin-bottom: 14px;
}
.sub-line {
  font-size: 12px;
  color: var(--color-text-muted);
}
.ok-hint {
  color: var(--color-success);
  font-weight: 400;
}
@media (max-width: 900px) {
  .agent-split-layout {
    grid-template-columns: 1fr;
  }
}
</style>
