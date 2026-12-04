<script setup lang="ts">
/**
 * 管理后台代充任务审计与异常解锁视图。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import type { AdminAgentConfigView, AdminTaskView, PageResult } from '@/types/api'
import { httpRequest } from '@/utils/http'

const agents = ref<AdminAgentConfigView[]>([])
const taskPage = ref<PageResult<AdminTaskView>>({
  items: [],
  page: 0,
  size: 20,
  totalElements: 0,
  totalPages: 0
})
const filters = reactive({
  agentCode: '',
  status: '',
  keyword: '',
  page: 0
})
const activeTask = ref<AdminTaskView | null>(null)
const errorMsg = ref<string>('')

async function fetchTasks() {
  errorMsg.value = ''
  try {
    if (agents.value.length === 0) {
      agents.value = await httpRequest<AdminAgentConfigView[]>(API_ENDPOINTS.ADMIN_AGENTS)
    }
    const params = new URLSearchParams()
    if (filters.agentCode) params.set('agentCode', filters.agentCode)
    if (filters.status) params.set('status', filters.status)
    if (filters.keyword.trim()) params.set('keyword', filters.keyword.trim())
    params.set('page', String(filters.page))
    params.set('size', '20')
    taskPage.value = await httpRequest<PageResult<AdminTaskView>>(
      `${API_ENDPOINTS.ADMIN_TASKS}?${params.toString()}`
    )
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '加载任务记录失败'
  }
}

onMounted(fetchTasks)

async function handleResetCard(task: AdminTaskView) {
  if (!window.confirm(`确认强制终止/重置任务 ${task.taskNo} 并将其关联卡密恢复为待激活状态吗？`)) {
    return
  }
  try {
    await httpRequest(`${API_ENDPOINTS.ADMIN_TASKS}/${task.id}/reset-card`, { method: 'POST' })
    await fetchTasks()
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '重置失败'
  }
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>代充任务流水审计</h1>
        <p>查看全站核销请求阶段轨迹、脱敏凭据摘要与上游回执单号</p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" @click="fetchTasks">
        <SvgIcon name="refresh" :size="15" />
        <span>刷新列表</span>
      </button>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>

    <div class="filter-bar">
      <select v-model="filters.agentCode" class="select-control" style="max-width: 180px" @change="filters.page = 0; fetchTasks()">
        <option value="">全部代充类型</option>
        <option v-for="ag in agents" :key="ag.agentCode" :value="ag.agentCode">{{ ag.agentName }}</option>
      </select>
      <select v-model="filters.status" class="select-control" style="max-width: 180px" @change="filters.page = 0; fetchTasks()">
        <option value="">全部任务状态</option>
        <option value="PROCESSING">代充执行中</option>
        <option value="SUCCESS">充值成功</option>
        <option value="FAILED">充值失败</option>
      </select>
      <input
        v-model="filters.keyword"
        class="input-control mono"
        style="max-width: 280px"
        placeholder="搜索任务单号 / 卡密 / 回执单号"
        @keyup.enter="filters.page = 0; fetchTasks()"
      />
      <button type="button" class="btn btn-outline" @click="filters.page = 0; fetchTasks()">查询</button>
    </div>

    <div class="table-box">
      <table class="data-table">
        <thead>
          <tr>
            <th>任务单号 / 卡密</th>
            <th>业务 / 套餐 / 驱动</th>
            <th>脱敏凭据摘要</th>
            <th>状态与进度</th>
            <th>上游回执 / 时间</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="t in taskPage.items" :key="t.id">
            <td class="mono">
              <strong>{{ t.taskNo }}</strong>
              <div class="sub-line">{{ t.cardCode }}</div>
            </td>
            <td>
              <strong>{{ t.agentName }}</strong> · {{ t.planName }}
              <div class="sub-line">{{ t.driverModeLabel }}</div>
            </td>
            <td class="mono sub-line">{{ t.maskedCredential }}</td>
            <td>
              <span
                class="badge"
                :class="{
                  'badge-success': t.status === 'SUCCESS',
                  'badge-danger': t.status === 'FAILED',
                  'badge-warning': t.status === 'PROCESSING' || t.status === 'PENDING'
                }"
              >
                {{ t.statusLabel }} ({{ t.progressPercent }}%)
              </span>
            </td>
            <td class="mono sub-line">
              <div v-if="t.upstreamOrderId">回执: {{ t.upstreamOrderId }}</div>
              <div>时间: {{ t.createdAt }}</div>
            </td>
            <td>
              <div class="row-actions">
                <button type="button" class="btn btn-outline btn-sm" @click="activeTask = t">轨迹明细</button>
                <button
                  v-if="t.status !== 'SUCCESS'"
                  type="button"
                  class="btn btn-danger-outline btn-sm"
                  @click="handleResetCard(t)"
                >
                  重置卡密
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- 阶段轨迹明细弹窗 -->
    <div v-if="activeTask" class="modal-backdrop" @click.self="activeTask = null">
      <div class="modal-panel" style="max-width: 560px">
        <h2 style="margin: 0 0 12px; font-size: 18px">任务阶段执行轨迹</h2>
        <p class="mono sub-line" style="margin: 0 0 16px">
          单号：{{ activeTask.taskNo }} ｜ 卡密：{{ activeTask.cardCode }}
        </p>
        <div class="steps-box">
          <div v-for="st in activeTask.steps" :key="st.stepCode" class="step-item">
            <div class="step-item-top">
              <strong>{{ st.stepTitle }}</strong>
              <span class="badge">{{ st.statusLabel }}</span>
            </div>
            <div class="sub-line">{{ st.detailMessage }}</div>
            <div class="mono sub-line">{{ st.updatedAt }}</div>
          </div>
        </div>
        <div style="margin-top: 16px; text-align: right">
          <button type="button" class="btn btn-primary" @click="activeTask = null">关闭</button>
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
.steps-box {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.step-item {
  padding: 10px 12px;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  background-color: var(--color-bg-subtle);
}
.step-item-top {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}
</style>
