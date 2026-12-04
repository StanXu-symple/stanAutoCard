<script setup lang="ts">
/**
 * 管理后台卡密仓库管理视图：支持批量随机生成、手工粘贴导入、TXT 导出与状态管控。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import type {
  AdminAgentConfigView,
  AdminCardView,
  AdminPlanView,
  BatchCardsResultResponse,
  PageResult
} from '@/types/api'
import { downloadAdminTextFile, httpRequest } from '@/utils/http'

const agents = ref<AdminAgentConfigView[]>([])
const plans = ref<AdminPlanView[]>([])
const cardPage = ref<PageResult<AdminCardView>>({
  items: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0
})
const errorMsg = ref<string>('')

const filters = reactive({
  agentCode: '',
  planId: '',
  status: '',
  keyword: '',
  page: 0
})

const showGenModal = ref<boolean>(false)
const showImportModal = ref<boolean>(false)
const batchResult = ref<BatchCardsResultResponse | null>(null)
const copiedToast = ref<boolean>(false)

const genForm = reactive({
  planId: 0,
  count: 20,
  customPrefix: '',
  remark: ''
})

const importForm = reactive({
  planId: 0,
  rawCodesText: '',
  remark: ''
})

async function loadPlansAndCards() {
  errorMsg.value = ''
  try {
    const [agentList, planList] = await Promise.all([
      httpRequest<AdminAgentConfigView[]>(API_ENDPOINTS.ADMIN_AGENTS),
      httpRequest<AdminPlanView[]>(API_ENDPOINTS.ADMIN_PLANS)
    ])
    agents.value = agentList
    plans.value = planList
    if (planList.length > 0 && !genForm.planId) {
      genForm.planId = planList[0].id
      importForm.planId = planList[0].id
    }
    await fetchCards()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '加载卡密数据失败'
  }
}

async function fetchCards() {
  const params = new URLSearchParams()
  if (filters.agentCode) params.set('agentCode', filters.agentCode)
  if (filters.planId) params.set('planId', filters.planId)
  if (filters.status) params.set('status', filters.status)
  if (filters.keyword.trim()) params.set('keyword', filters.keyword.trim())
  params.set('page', String(filters.page))
  params.set('size', '20')

  cardPage.value = await httpRequest<PageResult<AdminCardView>>(
    `${API_ENDPOINTS.ADMIN_CARDS}?${params.toString()}`
  )
}

onMounted(loadPlansAndCards)

function triggerSearch() {
  filters.page = 0
  fetchCards()
}

async function handleGenerate() {
  errorMsg.value = ''
  try {
    const res = await httpRequest<BatchCardsResultResponse>(API_ENDPOINTS.ADMIN_CARDS_GENERATE, {
      method: 'POST',
      body: JSON.stringify(genForm)
    })
    batchResult.value = res
    showGenModal.value = false
    await fetchCards()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '生成卡密失败'
  }
}

async function handleImport() {
  errorMsg.value = ''
  try {
    const res = await httpRequest<BatchCardsResultResponse>(API_ENDPOINTS.ADMIN_CARDS_IMPORT, {
      method: 'POST',
      body: JSON.stringify(importForm)
    })
    batchResult.value = res
    showImportModal.value = false
    importForm.rawCodesText = ''
    await fetchCards()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '导入卡密失败'
  }
}

async function handleExport() {
  const params = new URLSearchParams()
  if (filters.agentCode) params.set('agentCode', filters.agentCode)
  if (filters.planId) params.set('planId', filters.planId)
  if (filters.status) params.set('status', filters.status)
  if (filters.keyword.trim()) params.set('keyword', filters.keyword.trim())
  await downloadAdminTextFile(
    `${API_ENDPOINTS.ADMIN_CARDS_EXPORT}?${params.toString()}`,
    'stan-autocard-export.txt'
  )
}

async function toggleFreeze(card: AdminCardView) {
  const target = card.status === 'DISABLED' ? 'UNUSED' : 'DISABLED'
  try {
    await httpRequest(`${API_ENDPOINTS.ADMIN_CARDS}/${card.id}/status`, {
      method: 'PATCH',
      body: JSON.stringify({ status: target })
    })
    await fetchCards()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '变更状态失败'
  }
}

async function handleDelete(card: AdminCardView) {
  if (!window.confirm(`确定删除卡密 ${card.cardCode} 吗？`)) return
  try {
    await httpRequest(`${API_ENDPOINTS.ADMIN_CARDS}/${card.id}`, { method: 'DELETE' })
    await fetchCards()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '删除失败'
  }
}

function copyBatchCodes() {
  if (!batchResult.value) return
  navigator.clipboard?.writeText(batchResult.value.generatedCodes.join('\n'))
  copiedToast.value = true
  setTimeout(() => {
    copiedToast.value = false
  }, 2000)
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>卡密仓库管理</h1>
        <p>生成高强度防猜充值码并一键导出至您的发卡机器人或发卡商城</p>
      </div>
      <div class="head-btns">
        <button type="button" class="btn btn-outline" @click="handleExport">
          <SvgIcon name="download" :size="15" />
          <span>导出当前筛选 TXT</span>
        </button>
        <button type="button" class="btn btn-outline" @click="showImportModal = true">
          <SvgIcon name="upload" :size="15" />
          <span>批量导入</span>
        </button>
        <button type="button" class="btn btn-primary" @click="showGenModal = true">
          <SvgIcon name="plus" :size="16" />
          <span>批量生成卡密</span>
        </button>
      </div>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>

    <!-- 多条件筛选栏 -->
    <div class="filter-bar">
      <select v-model="filters.agentCode" class="select-control" style="max-width: 180px" @change="triggerSearch">
        <option value="">全部代充类型</option>
        <option v-for="ag in agents" :key="ag.agentCode" :value="ag.agentCode">{{ ag.agentName }}</option>
      </select>

      <select v-model="filters.planId" class="select-control" style="max-width: 240px" @change="triggerSearch">
        <option value="">全部套餐档位</option>
        <option v-for="p in plans" :key="p.id" :value="String(p.id)">{{ p.planName }}</option>
      </select>

      <select v-model="filters.status" class="select-control" style="max-width: 170px" @change="triggerSearch">
        <option value="">全部卡密状态</option>
        <option value="UNUSED">待激活</option>
        <option value="RECHARGING">充值执行中</option>
        <option value="USED">已核销完成</option>
        <option value="FAILED">充值失败可重试</option>
        <option value="DISABLED">已冻结作废</option>
      </select>

      <input
        v-model="filters.keyword"
        class="input-control mono"
        style="max-width: 260px"
        placeholder="搜索卡密或批次备注..."
        @keyup.enter="triggerSearch"
      />

      <button type="button" class="btn btn-outline" @click="triggerSearch">筛选</button>
    </div>

    <div class="table-box">
      <table class="data-table">
        <thead>
          <tr>
            <th>卡密编码</th>
            <th>所属业务 / 套餐</th>
            <th>状态</th>
            <th>批次号 / 备注</th>
            <th>创建时间 / 核销时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="c in cardPage.items" :key="c.id">
            <td class="mono"><strong>{{ c.cardCode }}</strong></td>
            <td>
              <span>{{ c.agentName }}</span>
              <div class="sub-line">{{ c.planName }}</div>
            </td>
            <td>
              <span
                class="badge"
                :class="{
                  'badge-success': c.status === 'USED',
                  'badge-warning': c.status === 'RECHARGING' || c.status === 'FAILED',
                  'badge-danger': c.status === 'DISABLED'
                }"
              >
                {{ c.statusLabel }}
              </span>
            </td>
            <td>
              <span class="mono sub-line">{{ c.batchNo }}</span>
              <div v-if="c.remark" class="sub-line">{{ c.remark }}</div>
            </td>
            <td class="mono sub-line">
              <div>创: {{ c.createdAt }}</div>
              <div v-if="c.usedAt">核: {{ c.usedAt }}</div>
            </td>
            <td>
              <div v-if="c.status !== 'USED' && c.status !== 'RECHARGING'" class="row-actions">
                <button type="button" class="btn btn-outline btn-sm" @click="toggleFreeze(c)">
                  {{ c.status === 'DISABLED' ? '恢复可用' : '冻结' }}
                </button>
                <button type="button" class="btn btn-danger-outline btn-sm" @click="handleDelete(c)">
                  删除
                </button>
              </div>
              <span v-else class="sub-line">已锁定归档</span>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <div v-if="cardPage.totalPages > 1" class="pager-row">
      <button
        type="button"
        class="btn btn-outline btn-sm"
        :disabled="filters.page <= 0"
        @click="filters.page--; fetchCards()"
      >
        上一页
      </button>
      <span class="tabular">第 {{ cardPage.page + 1 }} / {{ cardPage.totalPages }} 页（共 {{ cardPage.totalElements }} 张）</span>
      <button
        type="button"
        class="btn btn-outline btn-sm"
        :disabled="filters.page + 1 >= cardPage.totalPages"
        @click="filters.page++; fetchCards()"
      >
        下一页
      </button>
    </div>

    <!-- 批量生成卡密模态框 -->
    <div v-if="showGenModal" class="modal-backdrop" @click.self="showGenModal = false">
      <div class="modal-panel">
        <h2 style="margin: 0 0 16px; font-size: 18px">批量生成高强度卡密</h2>
        <form @submit.prevent="handleGenerate">
          <div class="form-block">
            <label class="field-label">绑定套餐档位</label>
            <select v-model.number="genForm.planId" required class="select-control">
              <option v-for="p in plans" :key="p.id" :value="p.id">
                [{{ p.agentName }}] {{ p.planName }}
              </option>
            </select>
          </div>
          <div class="two-col">
            <div>
              <label class="field-label">生成数量（1~500）</label>
              <input v-model.number="genForm.count" type="number" min="1" max="500" required class="input-control" />
            </div>
            <div>
              <label class="field-label">自定义前缀（选填）</label>
              <input v-model="genForm.customPrefix" maxlength="6" class="input-control mono" placeholder="如 GMN / GPT" />
            </div>
          </div>
          <div class="form-block">
            <label class="field-label">批次备注（选填）</label>
            <input v-model="genForm.remark" class="input-control" placeholder="例如：供 Telegram 发卡商城首批库存" />
          </div>
          <div class="modal-btns">
            <button type="button" class="btn btn-outline" @click="showGenModal = false">取消</button>
            <button type="submit" class="btn btn-primary">立即生成</button>
          </div>
        </form>
      </div>
    </div>

    <!-- 批量导入模态框 -->
    <div v-if="showImportModal" class="modal-backdrop" @click.self="showImportModal = false">
      <div class="modal-panel">
        <h2 style="margin: 0 0 16px; font-size: 18px">手工批量导入卡密</h2>
        <form @submit.prevent="handleImport">
          <div class="form-block">
            <label class="field-label">绑定套餐档位</label>
            <select v-model.number="importForm.planId" required class="select-control">
              <option v-for="p in plans" :key="p.id" :value="p.id">
                [{{ p.agentName }}] {{ p.planName }}
              </option>
            </select>
          </div>
          <div class="form-block">
            <label class="field-label">卡密列表（一行一个，自动去重转大写）</label>
            <textarea v-model="importForm.rawCodesText" rows="6" required class="textarea-control mono" placeholder="GMN-XXXX-XXXX-XXXX" />
          </div>
          <div class="form-block">
            <label class="field-label">导入备注（选填）</label>
            <input v-model="importForm.remark" class="input-control" />
          </div>
          <div class="modal-btns">
            <button type="button" class="btn btn-outline" @click="showImportModal = false">取消</button>
            <button type="submit" class="btn btn-primary">确认导入</button>
          </div>
        </form>
      </div>
    </div>

    <!-- 生成/导入成功回执与一键复制弹窗 -->
    <div v-if="batchResult" class="modal-backdrop" @click.self="batchResult = null">
      <div class="modal-panel">
        <h2 style="margin: 0 0 8px; font-size: 18px">卡密入库完成</h2>
        <p style="margin: 0 0 12px; font-size: 13px; color: var(--color-text-secondary)">
          批次号 <strong class="mono">{{ batchResult.batchNo }}</strong> · 成功入库
          <strong>{{ batchResult.createdCount }}</strong> 张
          <template v-if="batchResult.skippedDuplicateCount > 0">
            （跳过重复 {{ batchResult.skippedDuplicateCount }} 张）
          </template>
        </p>
        <textarea
          readonly
          rows="8"
          class="textarea-control mono"
          :value="batchResult.generatedCodes.join('\n')"
        />
        <div class="modal-btns">
          <button type="button" class="btn btn-outline" @click="copyBatchCodes">
            <SvgIcon name="copy" :size="15" />
            <span>{{ copiedToast ? '已复制到剪贴板' : '一键复制全部卡密' }}</span>
          </button>
          <button type="button" class="btn btn-primary" @click="batchResult = null">完成</button>
        </div>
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
.head-btns,
.filter-bar,
.row-actions {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
.filter-bar {
  margin-bottom: 16px;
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
}
.data-table td {
  padding: 12px 16px;
  border-bottom: 1px solid var(--color-border);
}
.sub-line {
  font-size: 12px;
  color: var(--color-text-muted);
}
.pager-row {
  margin-top: 16px;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  font-size: 13px;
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
  margin-top: 16px;
}
</style>
