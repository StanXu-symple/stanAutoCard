<script setup lang="ts">
/**
 * 管理后台套餐档位 CRUD 视图。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import type { AdminAgentConfigView, AdminPlanView } from '@/types/api'
import { httpRequest } from '@/utils/http'

const plans = ref<AdminPlanView[]>([])
const agents = ref<AdminAgentConfigView[]>([])
const errorMsg = ref<string>('')
const modalOpen = ref<boolean>(false)
const editingId = ref<number | null>(null)
const saving = ref<boolean>(false)

const form = reactive({
  agentCode: 'gemini',
  planName: '',
  tierCode: '',
  priceText: '',
  badgeText: '',
  description: '',
  featuresText: '',
  buyUrl: '',
  status: 'ACTIVE' as 'ACTIVE' | 'OFFLINE',
  sortOrder: 10
})

async function loadData() {
  errorMsg.value = ''
  try {
    const [planList, agentList] = await Promise.all([
      httpRequest<AdminPlanView[]>(API_ENDPOINTS.ADMIN_PLANS),
      httpRequest<AdminAgentConfigView[]>(API_ENDPOINTS.ADMIN_AGENTS)
    ])
    plans.value = planList
    agents.value = agentList
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '加载套餐列表失败'
  }
}

onMounted(loadData)

function openCreate() {
  editingId.value = null
  form.agentCode = agents.value[0]?.agentCode || 'gemini'
  form.planName = ''
  form.tierCode = ''
  form.priceText = ''
  form.badgeText = ''
  form.description = ''
  form.featuresText = ''
  form.buyUrl = ''
  form.status = 'ACTIVE'
  form.sortOrder = 10
  modalOpen.value = true
}

function openEdit(item: AdminPlanView) {
  editingId.value = item.id
  form.agentCode = item.agentCode
  form.planName = item.planName
  form.tierCode = item.tierCode
  form.priceText = item.priceText
  form.badgeText = item.badgeText || ''
  form.description = item.description || ''
  form.featuresText = (item.features || []).join('\n')
  form.buyUrl = item.buyUrl || ''
  form.status = item.status
  form.sortOrder = item.sortOrder
  modalOpen.value = true
}

async function handleSave() {
  saving.value = true
  errorMsg.value = ''
  try {
    const payload = {
      agentCode: form.agentCode,
      planName: form.planName,
      tierCode: form.tierCode,
      priceText: form.priceText,
      badgeText: form.badgeText,
      description: form.description,
      features: form.featuresText
        .split(/\r?\n/)
        .map((s) => s.trim())
        .filter(Boolean),
      buyUrl: form.buyUrl,
      status: form.status,
      sortOrder: Number(form.sortOrder) || 10
    }

    if (editingId.value) {
      await httpRequest(`${API_ENDPOINTS.ADMIN_PLANS}/${editingId.value}`, {
        method: 'PUT',
        body: JSON.stringify(payload)
      })
    } else {
      await httpRequest(API_ENDPOINTS.ADMIN_PLANS, {
        method: 'POST',
        body: JSON.stringify(payload)
      })
    }
    modalOpen.value = false
    await loadData()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '保存套餐失败'
  } finally {
    saving.value = false
  }
}

async function handleDelete(item: AdminPlanView) {
  if (!window.confirm(`确认删除套餐「${item.planName}」吗？`)) return
  errorMsg.value = ''
  try {
    await httpRequest(`${API_ENDPOINTS.ADMIN_PLANS}/${item.id}`, { method: 'DELETE' })
    await loadData()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '删除失败'
  }
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>套餐档位管理</h1>
        <p>管理门户展示的各业务代充方案、上游档位编码与外链购卡地址</p>
      </div>
      <button type="button" class="btn btn-primary" @click="openCreate">
        <SvgIcon name="plus" :size="16" />
        <span>新建套餐档位</span>
      </button>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>

    <div class="table-box">
      <table class="data-table">
        <thead>
          <tr>
            <th>ID / 排序</th>
            <th>所属 Agent</th>
            <th>套餐名称 / 档位编码</th>
            <th>展示价格</th>
            <th>状态</th>
            <th>关联卡密</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="p in plans" :key="p.id">
            <td class="mono">#{{ p.id }} ({{ p.sortOrder }})</td>
            <td><span class="badge">{{ p.agentName }}</span></td>
            <td>
              <strong>{{ p.planName }}</strong>
              <div class="mono sub-line">{{ p.tierCode }}</div>
            </td>
            <td class="tabular">{{ p.priceText }}</td>
            <td>
              <span class="badge" :class="p.status === 'ACTIVE' ? 'badge-success' : ''">
                {{ p.statusLabel }}
              </span>
            </td>
            <td class="tabular">{{ p.cardCount }} 张</td>
            <td>
              <div class="row-actions">
                <button type="button" class="btn btn-outline btn-sm" @click="openEdit(p)">编辑</button>
                <button
                  type="button"
                  class="btn btn-danger-outline btn-sm"
                  :disabled="p.cardCount > 0"
                  @click="handleDelete(p)"
                >
                  删除
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 新建/编辑套餐弹窗 -->
    <div v-if="modalOpen" class="modal-backdrop" @click.self="modalOpen = false">
      <div class="modal-panel" style="max-width: 580px">
        <h2 style="margin: 0 0 16px; font-size: 18px">
          {{ editingId ? '编辑套餐档位' : '新建套餐档位' }}
        </h2>
        <form @submit.prevent="handleSave">
          <div class="two-col">
            <div>
              <label class="field-label">所属代充模块</label>
              <select v-model="form.agentCode" class="select-control">
                <option v-for="ag in agents" :key="ag.agentCode" :value="ag.agentCode">
                  {{ ag.agentName }} ({{ ag.agentCode }})
                </option>
              </select>
            </div>
            <div>
              <label class="field-label">上下架状态</label>
              <select v-model="form.status" class="select-control">
                <option value="ACTIVE">上架展示</option>
                <option value="OFFLINE">下架隐藏</option>
              </select>
            </div>
          </div>

          <div class="form-block">
            <label class="field-label">套餐展示名称</label>
            <input v-model="form.planName" required class="input-control" placeholder="例如：Gemini Pro 官方正版月度代充" />
          </div>

          <div class="two-col">
            <div>
              <label class="field-label">上游档位编码（tierCode）</label>
              <input v-model="form.tierCode" required class="input-control mono" placeholder="例如：gemini_pro_monthly" />
            </div>
            <div>
              <label class="field-label">价格文案</label>
              <input v-model="form.priceText" required class="input-control" placeholder="例如：¥129 / 月" />
            </div>
          </div>

          <div class="two-col">
            <div>
              <label class="field-label">推荐角标（选填）</label>
              <input v-model="form.badgeText" class="input-control" placeholder="例如：主推方案" />
            </div>
            <div>
              <label class="field-label">排序权重（越小越靠前）</label>
              <input v-model.number="form.sortOrder" type="number" class="input-control" />
            </div>
          </div>

          <div class="form-block">
            <label class="field-label">套餐一句话描述</label>
            <input v-model="form.description" class="input-control" placeholder="显示在套餐卡片副标题处" />
          </div>

          <div class="form-block">
            <label class="field-label">支持权益列表（每行一条）</label>
            <textarea v-model="form.featuresText" rows="4" class="textarea-control" placeholder="每行输入一项模型或会员权益说明" />
          </div>

          <div class="form-block">
            <label class="field-label">专属外链购卡地址（留空则复用门户全局购卡链接）</label>
            <input v-model="form.buyUrl" class="input-control mono" placeholder="https://..." />
          </div>

          <div class="modal-btns">
            <button type="button" class="btn btn-outline" @click="modalOpen = false">取消</button>
            <button type="submit" class="btn btn-primary" :disabled="saving">
              {{ saving ? '保存中...' : '保存套餐' }}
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
  margin-bottom: var(--space-6);
  gap: 12px;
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
.table-box {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow-x: auto;
}
.data-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  text-align: left;
}
.data-table th {
  padding: 12px 16px;
  background-color: var(--color-bg-subtle);
  border-bottom: 1px solid var(--color-border);
  color: var(--color-text-secondary);
  white-space: nowrap;
}
.data-table td {
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border);
}
.data-table tbody tr:last-child td {
  border-bottom: none;
}
.sub-line {
  font-size: 12px;
  color: var(--color-text-muted);
}
.row-actions {
  display: flex;
  gap: 8px;
}
.two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  margin-bottom: 14px;
}
.form-block {
  margin-bottom: 14px;
}
.modal-btns {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 18px;
}
</style>
