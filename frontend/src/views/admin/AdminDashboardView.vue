<script setup lang="ts">
/**
 * 管理后台核心运营概览仪表盘视图。
 */
import { onMounted, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS, ROUTE_PATHS } from '@/constants/uiConstants'
import type { DashboardSummaryResponse } from '@/types/api'
import { httpRequest } from '@/utils/http'

const summary = ref<DashboardSummaryResponse | null>(null)
const loading = ref<boolean>(true)
const errorMsg = ref<string>('')

async function loadSummary() {
  loading.value = true
  errorMsg.value = ''
  try {
    summary.value = await httpRequest<DashboardSummaryResponse>(API_ENDPOINTS.ADMIN_DASHBOARD)
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '加载统计指标失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadSummary)
</script>

<template>
  <div class="admin-page">
    <div class="page-head">
      <div>
        <h1>运营概览仪表盘</h1>
        <p>实时掌握卡密库存、核销成功率与已挂载代充 Agent 模块健康度</p>
      </div>
      <button type="button" class="btn btn-outline btn-sm" @click="loadSummary">
        <SvgIcon name="refresh" :size="15" />
        <span>刷新数据</span>
      </button>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>

    <template v-if="summary && !loading">
      <div class="kpi-grid">
        <div class="kpi-card">
          <span class="kpi-label">待激活可用卡密</span>
          <strong class="kpi-value tabular">{{ summary.unusedCards }}</strong>
          <span class="kpi-sub">库存总计 {{ summary.totalCards }} 张</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">今日核销成功</span>
          <strong class="kpi-value tabular">{{ summary.todayUsedCards }}</strong>
          <span class="kpi-sub">累计已核销 {{ summary.usedCards }} 张</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">正在执行代充中</span>
          <strong class="kpi-value tabular">{{ summary.processingTasks }}</strong>
          <span class="kpi-sub">累计总任务 {{ summary.totalTasks }} 笔</span>
        </div>
        <div class="kpi-card">
          <span class="kpi-label">失败待重试卡密</span>
          <strong class="kpi-value tabular">{{ summary.failedCards }}</strong>
          <span class="kpi-sub">已冻结 {{ summary.disabledCards }} 张</span>
        </div>
      </div>

      <section class="panel-box">
        <div class="panel-head">
          <h2>代充类型与路由运行状态</h2>
          <router-link :to="ROUTE_PATHS.ADMIN_AGENTS" class="btn btn-outline btn-sm">
            <span>管理代充类型</span>
            <SvgIcon name="arrow-right" :size="14" />
          </router-link>
        </div>

        <div class="agent-cards-grid">
          <div v-for="ag in summary.agents" :key="ag.agentCode" class="agent-status-card">
            <div class="ag-top">
              <div>
                <strong>{{ ag.agentName }}</strong>
                <span class="mono ag-code">编码: {{ ag.agentCode }} · 路由: {{ ag.routePath }}</span>
              </div>
              <span class="badge" :class="ag.enabled ? 'badge-success' : 'badge-warning'">
                {{ ag.enabled ? '门户已开启' : '已关闭隐藏' }}
              </span>
            </div>
            <div class="ag-meta">
              <span>当前驱动：<strong>{{ ag.driverModeLabel }}</strong></span>
              <span :class="ag.healthy ? 'ok-text' : 'err-text'">{{ ag.healthDetail }}</span>
            </div>
          </div>
        </div>
      </section>
    </template>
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
  font-weight: 700;
}

.page-head p {
  margin: 0;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
  margin-bottom: var(--space-6);
}

.kpi-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: 20px;
}

.kpi-label {
  display: block;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.kpi-value {
  display: block;
  margin: 8px 0 4px;
  font-size: 28px;
  font-weight: 700;
}

.kpi-sub {
  font-size: 12px;
  color: var(--color-text-muted);
}

.panel-box {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 18px;
}

.panel-head h2 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.agent-cards-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 14px;
}

.agent-status-card {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
  padding: 16px;
  background-color: var(--color-bg-subtle);
}

.ag-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
}

.ag-code {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.ag-meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 13px;
  color: var(--color-text-secondary);
}

.ok-text {
  color: var(--color-success);
}

.err-text {
  color: var(--color-danger);
}

@media (max-width: 960px) {
  .kpi-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
