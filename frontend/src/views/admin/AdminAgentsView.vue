<script setup lang="ts">
/**
 * 管理后台「代充类型与路由管理」视图。
 * 支持：
 * 1. 一键动态开启 / 关闭 Gemini 代充、GPT 代充及任意代充入口；
 * 2. 动态新增自定义代充类型（如 Claude 代充、Cursor 代充等）并联动套餐与卡密系统；
 * 3. 为每个代充类型独立配置跳转路由（如 /recharge/gemini、/recharge/claude 或外链）及加密上游通道。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import type { AdminAgentConfigView, CredentialFieldSpec } from '@/types/api'
import { httpRequest } from '@/utils/http'

const agents = ref<AdminAgentConfigView[]>([])
const selectedAgent = ref<AdminAgentConfigView | null>(null)
const saving = ref<boolean>(false)
const togglingCode = ref<string>('')
const feedbackMsg = ref<string>('')
const errorMsg = ref<string>('')

const showCreateModal = ref<boolean>(false)
const creating = ref<boolean>(false)

const createForm = reactive({
  agentCode: '',
  agentName: '',
  routePath: '',
  brandBadge: '',
  subtitle: '',
  primaryFieldLabel: '授权凭据 / Token',
  primaryFieldPlaceholder: '请粘贴取号页面返回的授权 Token 或会话凭据',
  enabled: true,
  sortOrder: 30
})

const editForm = reactive({
  agentName: '',
  routePath: '',
  brandBadge: '',
  subtitle: '',
  highlightBadgesText: '',
  primaryFieldLabel: '',
  primaryFieldPlaceholder: '',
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

async function loadAgents(preferredCode?: string) {
  errorMsg.value = ''
  try {
    const list = await httpRequest<AdminAgentConfigView[]>(API_ENDPOINTS.ADMIN_AGENTS)
    agents.value = list
    if (list.length > 0) {
      const targetCode = preferredCode || selectedAgent.value?.agentCode || list[0].agentCode
      const matched = list.find((a) => a.agentCode === targetCode) || list[0]
      selectAgent(matched)
    } else {
      selectedAgent.value = null
    }
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '读取代充类型列表失败'
  }
}

function selectAgent(ag: AdminAgentConfigView) {
  selectedAgent.value = ag
  editForm.agentName = ag.agentName
  editForm.routePath = ag.routePath
  editForm.brandBadge = ag.brandBadge
  editForm.subtitle = ag.subtitle
  editForm.highlightBadgesText = (ag.highlightBadges || []).join('\n')
  editForm.primaryFieldLabel = ag.credentialFields?.[0]?.label || '授权凭据 / Token'
  editForm.primaryFieldPlaceholder = ag.credentialFields?.[0]?.placeholder || ''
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

onMounted(() => loadAgents())

function openCreateModal() {
  createForm.agentCode = ''
  createForm.agentName = ''
  createForm.routePath = ''
  createForm.brandBadge = ''
  createForm.subtitle = ''
  createForm.primaryFieldLabel = '授权凭据 / Token'
  createForm.primaryFieldPlaceholder = '请粘贴取号页面返回的授权 Token 或会话凭据'
  createForm.enabled = true
  createForm.sortOrder = (agents.value.length + 1) * 10
  showCreateModal.value = true
}

function syncDefaultRouteOnCodeInput() {
  const clean = createForm.agentCode.trim().toLowerCase()
  if (clean && (!createForm.routePath || createForm.routePath.startsWith('/recharge/'))) {
    createForm.routePath = `/recharge/${clean}`
  }
}

async function handleCreateAgentType() {
  creating.value = true
  errorMsg.value = ''
  feedbackMsg.value = ''
  try {
    const code = createForm.agentCode.trim().toLowerCase()
    const customFields: CredentialFieldSpec[] = [
      {
        fieldKey: 'authToken',
        label: createForm.primaryFieldLabel.trim() || '授权凭据 / Token',
        fieldType: 'TEXTAREA',
        required: true,
        placeholder: createForm.primaryFieldPlaceholder.trim() || '请粘贴授权凭据',
        helperText: '系统仅将该一次性凭据用于会员订阅开通核验，全程脱敏审计。',
        monospace: true
      },
      {
        fieldKey: 'accountHint',
        label: '目标账号标识 / 邮箱（选填核对）',
        fieldType: 'TEXT',
        required: false,
        placeholder: '选填，仅用于回执单核对归属账号',
        helperText: '',
        monospace: false
      }
    ]

    const created = await httpRequest<AdminAgentConfigView>(API_ENDPOINTS.ADMIN_AGENTS, {
      method: 'POST',
      body: JSON.stringify({
        agentCode: code,
        agentName: createForm.agentName.trim(),
        routePath: createForm.routePath.trim() || `/recharge/${code}`,
        brandBadge: createForm.brandBadge.trim() || code.toUpperCase(),
        subtitle: createForm.subtitle.trim() || `${createForm.agentName.trim()} 官方正规渠道自助开通`,
        enabled: createForm.enabled,
        driverMode: 'SANDBOX',
        credentialFields: customFields,
        sortOrder: Number(createForm.sortOrder) || 30
      })
    })
    showCreateModal.value = false
    feedbackMsg.value = `已新增代充类型「${created.agentName}」，门户路由：${created.routePath}`
    await loadAgents(created.agentCode)
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '新增代充类型失败'
  } finally {
    creating.value = false
  }
}

async function handleQuickToggle(ag: AdminAgentConfigView) {
  togglingCode.value = ag.agentCode
  errorMsg.value = ''
  feedbackMsg.value = ''
  try {
    const updated = await httpRequest<AdminAgentConfigView>(
      `${API_ENDPOINTS.ADMIN_AGENTS}/${ag.agentCode}/toggle`,
      {
        method: 'PATCH',
        body: JSON.stringify({ enabled: !ag.enabled })
      }
    )
    feedbackMsg.value = `「${updated.agentName}」入口已${updated.enabled ? '开启' : '关闭'}`
    await loadAgents(selectedAgent.value?.agentCode)
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '切换状态失败'
  } finally {
    togglingCode.value = ''
  }
}

async function handleSaveConfig() {
  if (!selectedAgent.value) return
  saving.value = true
  errorMsg.value = ''
  feedbackMsg.value = ''
  try {
    let updatedCredFields: CredentialFieldSpec[] | undefined
    if (!selectedAgent.value.builtin && selectedAgent.value.credentialFields?.length) {
      updatedCredFields = selectedAgent.value.credentialFields.map((item, idx) =>
        idx === 0
          ? {
              ...item,
              label: editForm.primaryFieldLabel.trim() || item.label,
              placeholder: editForm.primaryFieldPlaceholder.trim() || item.placeholder
            }
          : item
      )
    }

    const updated = await httpRequest<AdminAgentConfigView>(
      `${API_ENDPOINTS.ADMIN_AGENTS}/${selectedAgent.value.agentCode}/config`,
      {
        method: 'PUT',
        body: JSON.stringify({
          agentName: editForm.agentName,
          routePath: editForm.routePath,
          brandBadge: editForm.brandBadge,
          subtitle: editForm.subtitle,
          enabled: editForm.enabled,
          driverMode: editForm.driverMode,
          upstreamApiUrl: editForm.upstreamApiUrl,
          newApiKey: editForm.newApiKey,
          clearApiKey: editForm.clearApiKey,
          newCallbackSecret: editForm.newCallbackSecret,
          clearCallbackSecret: editForm.clearCallbackSecret,
          tokenGuideUrl: editForm.tokenGuideUrl,
          howToRecharge: editForm.howToRecharge,
          howToGetToken: editForm.howToGetToken,
          estimatedDuration: editForm.estimatedDuration,
          highlightBadges: editForm.highlightBadgesText
            .split(/\r?\n/)
            .map((s) => s.trim())
            .filter(Boolean),
          credentialFields: updatedCredFields,
          timeoutSeconds: editForm.timeoutSeconds,
          sandboxStepDelayMs: editForm.sandboxStepDelayMs,
          sortOrder: editForm.sortOrder
        })
      }
    )
    feedbackMsg.value = `代充类型「${updated.agentName}」（路由：${updated.routePath}）配置已保存生效`
    await loadAgents(updated.agentCode)
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '保存配置失败'
  } finally {
    saving.value = false
  }
}

async function handleDeleteCurrent() {
  if (!selectedAgent.value || selectedAgent.value.builtin) return
  if (!window.confirm(`确认删除自定义代充类型「${selectedAgent.value.agentName}」吗？`)) {
    return
  }
  errorMsg.value = ''
  feedbackMsg.value = ''
  try {
    const deletedName = selectedAgent.value.agentName
    await httpRequest(`${API_ENDPOINTS.ADMIN_AGENTS}/${selectedAgent.value.agentCode}`, {
      method: 'DELETE'
    })
    selectedAgent.value = null
    feedbackMsg.value = `已删除代充类型「${deletedName}」`
    await loadAgents()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '删除代充类型失败'
  }
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>代充类型与路由管理</h1>
        <p>动态开启/关闭 Gemini 代充、GPT 代充入口，或新增任意其它代充类型并配置路由跳转（如 /recharge/gemini）</p>
      </div>
      <button type="button" class="btn btn-primary" @click="openCreateModal">
        <SvgIcon name="plus" :size="16" />
        <span>新增代充类型</span>
      </button>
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
      <!-- 左侧：代充类型卡片列表（支持一键动态开启/关闭入口） -->
      <div class="module-list">
        <div
          v-for="ag in agents"
          :key="ag.agentCode"
          class="module-card"
          :class="{ active: selectedAgent?.agentCode === ag.agentCode }"
          @click="selectAgent(ag)"
        >
          <div class="module-card-top">
            <div class="title-group">
              <strong>{{ ag.agentName }}</strong>
              <span class="type-tag">{{ ag.builtin ? '内置' : '自定义' }}</span>
            </div>
            <button
              type="button"
              class="btn btn-sm"
              :class="ag.enabled ? 'btn-primary' : 'btn-outline'"
              :disabled="togglingCode === ag.agentCode"
              @click.stop="handleQuickToggle(ag)"
            >
              {{ ag.enabled ? '已开启' : '已关闭' }}
            </button>
          </div>
          <div class="mono route-line">路由: {{ ag.routePath }}</div>
          <div class="sub-line">
            编码: <span class="mono">{{ ag.agentCode }}</span> · 套餐 {{ ag.planCount }} · 卡密 {{ ag.cardCount }}
          </div>
        </div>
      </div>

      <!-- 右侧：代充类型路由、门户展示与通道详细编辑表单 -->
      <form v-if="selectedAgent" class="config-form-box" @submit.prevent="handleSaveConfig">
        <div class="cfg-head">
          <div>
            <h2>
              {{ selectedAgent.agentName }}
              <span class="badge" style="margin-left: 6px">
                {{ selectedAgent.builtin ? '系统内置模块' : '动态扩展类型' }}
              </span>
            </h2>
            <p class="mono sub-line">
              唯一编码: {{ selectedAgent.agentCode }} ｜ 异步回调: /api/callback/agent/{{ selectedAgent.agentCode }}
            </p>
          </div>
          <label class="switch-row">
            <input v-model="editForm.enabled" type="checkbox" />
            <span>开启门户与核销入口</span>
          </label>
        </div>

        <!-- 门户名称与路由跳转核心配置 -->
        <div class="two-col">
          <div>
            <label class="field-label">代充类型显示名称（门户导航与卡片标题）</label>
            <input v-model="editForm.agentName" required class="input-control" placeholder="如：Gemini 代充" />
          </div>
          <div>
            <label class="field-label">门户跳转路由（如 /recharge/gemini 或外链 URL）</label>
            <input
              v-model="editForm.routePath"
              required
              class="input-control mono"
              placeholder="/recharge/gemini"
            />
          </div>
        </div>

        <div class="two-col">
          <div>
            <label class="field-label">品牌角标文案</label>
            <input v-model="editForm.brandBadge" class="input-control" placeholder="如：GOOGLE · GEMINI" />
          </div>
          <div>
            <label class="field-label">门户排序权重（越小越靠前）</label>
            <input v-model.number="editForm.sortOrder" type="number" class="input-control" />
          </div>
        </div>

        <div class="form-block">
          <label class="field-label">代充工作台副标题文案</label>
          <input v-model="editForm.subtitle" class="input-control" />
        </div>

        <div class="form-block">
          <label class="field-label">工作台亮点胶囊标签（每行一条）</label>
          <textarea
            v-model="editForm.highlightBadgesText"
            rows="2"
            class="textarea-control"
            placeholder="每行输入一个亮点标签"
          />
        </div>

        <!-- 动态扩展类型支持直接配置步骤二凭据框文案 -->
        <div v-if="!selectedAgent.builtin" class="two-col">
          <div>
            <label class="field-label">步骤二主凭据输入框标题</label>
            <input v-model="editForm.primaryFieldLabel" class="input-control" placeholder="授权凭据 / Token" />
          </div>
          <div>
            <label class="field-label">步骤二主凭据输入占位提示</label>
            <input v-model="editForm.primaryFieldPlaceholder" class="input-control" />
          </div>
        </div>

        <div class="section-divider" />

        <div class="two-col">
          <div>
            <label class="field-label">执行驱动模式</label>
            <select v-model="editForm.driverMode" class="select-control">
              <option value="SANDBOX">SANDBOX（内置全链路沙箱模拟驱动）</option>
              <option value="HTTP_REMOTE">HTTP_REMOTE（调用外部真实 HTTP 代充接口）</option>
            </select>
          </div>
          <div>
            <label class="field-label">远程请求超时（秒）</label>
            <input v-model.number="editForm.timeoutSeconds" type="number" min="5" max="300" class="input-control" />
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

        <div class="two-col">
          <div>
            <label class="field-label">前台工作台「取号 / 获取凭据页面」指引链接</label>
            <input v-model="editForm.tokenGuideUrl" class="input-control mono" />
          </div>
          <div>
            <label class="field-label">预计耗时提示文案</label>
            <input v-model="editForm.estimatedDuration" class="input-control" />
          </div>
        </div>

        <div class="form-block">
          <label class="field-label">「如何充值？」说明文案</label>
          <textarea v-model="editForm.howToRecharge" rows="2" class="textarea-control" />
        </div>

        <div class="form-block">
          <label class="field-label">「如何获取凭据？」说明文案</label>
          <textarea v-model="editForm.howToGetToken" rows="2" class="textarea-control" />
        </div>

        <div class="form-foot-bar">
          <button
            v-if="!selectedAgent.builtin"
            type="button"
            class="btn btn-danger-outline"
            @click="handleDeleteCurrent"
          >
            <SvgIcon name="trash" :size="15" />
            <span>删除该代充类型</span>
          </button>
          <span v-else />

          <button type="submit" class="btn btn-primary btn-lg" :disabled="saving">
            <span>{{ saving ? '正在保存...' : '保存代充类型与路由配置' }}</span>
          </button>
        </div>
      </form>
    </div>

    <!-- 新增自定义代充类型模态框 -->
    <div v-if="showCreateModal" class="modal-backdrop" @click.self="showCreateModal = false">
      <div class="modal-panel" style="max-width: 560px">
        <h2 style="margin: 0 0 6px; font-size: 18px">新增代充类型</h2>
        <p class="sub-line" style="margin: 0 0 16px">
          创建后将同步出现在门户导航、套餐档位创建与卡密仓库中，并按所配路由自动开启三步核销工作台。
        </p>

        <form @submit.prevent="handleCreateAgentType">
          <div class="two-col">
            <div>
              <label class="field-label">代充类型唯一编码（英文/数字）</label>
              <input
                v-model="createForm.agentCode"
                required
                pattern="^[a-zA-Z0-9][a-zA-Z0-9_-]{1,31}$"
                class="input-control mono"
                placeholder="例如：claude / cursor"
                @input="syncDefaultRouteOnCodeInput"
              />
            </div>
            <div>
              <label class="field-label">代充类型显示名称</label>
              <input
                v-model="createForm.agentName"
                required
                class="input-control"
                placeholder="例如：Claude 代充"
              />
            </div>
          </div>

          <div class="form-block">
            <label class="field-label">跳转路由配置（默认 /recharge/{编码}，支持任意站内路由或外链）</label>
            <input
              v-model="createForm.routePath"
              required
              class="input-control mono"
              placeholder="例如：/recharge/claude"
            />
          </div>

          <div class="two-col">
            <div>
              <label class="field-label">品牌角标（选填）</label>
              <input v-model="createForm.brandBadge" class="input-control" placeholder="例如：ANTHROPIC · CLAUDE" />
            </div>
            <div>
              <label class="field-label">排序权重</label>
              <input v-model.number="createForm.sortOrder" type="number" class="input-control" />
            </div>
          </div>

          <div class="form-block">
            <label class="field-label">工作台副标题说明（选填）</label>
            <input
              v-model="createForm.subtitle"
              class="input-control"
              placeholder="例如：官方正规渠道 · 免密自助开通 Claude Pro / Max 会员"
            />
          </div>

          <div class="two-col">
            <div>
              <label class="field-label">步骤二凭据框标题</label>
              <input v-model="createForm.primaryFieldLabel" class="input-control" />
            </div>
            <div>
              <label class="field-label">步骤二凭据框占位提示</label>
              <input v-model="createForm.primaryFieldPlaceholder" class="input-control" />
            </div>
          </div>

          <label class="switch-row" style="margin-bottom: 16px">
            <input v-model="createForm.enabled" type="checkbox" />
            <span>创建后立即在门户开启入口</span>
          </label>

          <div class="modal-btns">
            <button type="button" class="btn btn-outline" @click="showCreateModal = false">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="creating">
              {{ creating ? '创建中...' : '确认新增代充类型' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<style scoped>
.page-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: var(--space-6);
  flex-wrap: wrap;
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
  grid-template-columns: 310px 1fr;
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
  gap: 8px;
  margin-bottom: 6px;
}
.title-group {
  display: flex;
  align-items: center;
  gap: 6px;
}
.type-tag {
  font-size: 11px;
  padding: 1px 6px;
  border-radius: var(--radius-sm);
  background-color: var(--color-surface-muted);
  color: var(--color-text-secondary);
}
.route-line {
  font-size: 12px;
  color: var(--color-accent);
  margin-bottom: 3px;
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
  display: flex;
  align-items: center;
}
.section-divider {
  height: 1px;
  background-color: var(--color-border);
  margin: 18px 0;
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
.form-foot-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 20px;
  padding-top: 16px;
  border-top: 1px solid var(--color-border);
}
.modal-btns {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
.sub-line {
  font-size: 12px;
  color: var(--color-text-muted);
}
.ok-hint {
  color: var(--color-success);
  font-weight: 400;
}
@media (max-width: 960px) {
  .agent-split-layout {
    grid-template-columns: 1fr;
  }
}
</style>
