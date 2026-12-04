<script setup lang="ts">
/**
 * 可复用「批量查询卡密状态」极简手风琴组件（支持最多 100 张卡密按行查询）。
 * 同时用于门户首页与各代充工作台底部。
 */
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS, ROUTE_PATHS, UI_THRESHOLDS, WORKBENCH_I18N } from '@/constants/uiConstants'
import type { CardPublicStatusItem } from '@/types/api'
import { httpRequest } from '@/utils/http'

const props = withDefaults(
  defineProps<{
    defaultExpanded?: boolean
    locale?: 'zh' | 'en'
  }>(),
  {
    defaultExpanded: false,
    locale: 'zh'
  }
)

const router = useRouter()
const expanded = ref<boolean>(props.defaultExpanded)
const rawInput = ref<string>('')
const querying = ref<boolean>(false)
const errorMessage = ref<string>('')
const results = ref<CardPublicStatusItem[]>([])

const t = computed(() => WORKBENCH_I18N[props.locale])

function resolveBadgeClass(item: CardPublicStatusItem): string {
  if (!item.exists || item.status === 'DISABLED') return 'badge badge-danger'
  if (item.status === 'USED') return 'badge badge-success'
  if (item.status === 'RECHARGING' || item.status === 'FAILED') return 'badge badge-warning'
  return 'badge'
}

async function handleQuery() {
  errorMessage.value = ''
  const codes = rawInput.value
    .split(/[\r\n,;]+/)
    .map((line) => line.trim())
    .filter(Boolean)

  if (codes.length === 0) {
    errorMessage.value = '请至少输入 1 个需要查询的充值卡密'
    return
  }
  if (codes.length > UI_THRESHOLDS.MAX_BATCH_QUERY_CARDS) {
    errorMessage.value = `单次最多支持查询 ${UI_THRESHOLDS.MAX_BATCH_QUERY_CARDS} 个卡密，当前输入了 ${codes.length} 个`
    return
  }

  querying.value = true
  try {
    results.value = await httpRequest<CardPublicStatusItem[]>(API_ENDPOINTS.PUBLIC_BATCH_QUERY, {
      method: 'POST',
      body: JSON.stringify({ cardCodes: codes })
    })
  } catch (err) {
    errorMessage.value = err instanceof Error ? err.message : '查询失败'
  } finally {
    querying.value = false
  }
}

function goRedeemCard(item: CardPublicStatusItem) {
  const targetRoute = item.agentRoutePath || (item.agentCode ? `${ROUTE_PATHS.RECHARGE_BASE}/${item.agentCode}` : '')
  if (!targetRoute) return
  if (targetRoute.startsWith('http://') || targetRoute.startsWith('https://')) {
    window.open(targetRoute, '_blank', 'noopener,noreferrer')
    return
  }
  router.push({
    path: targetRoute,
    query: { code: item.cardCode }
  })
}
</script>

<template>
  <section class="query-panel">
    <button
      type="button"
      class="query-header"
      :aria-expanded="expanded"
      @click="expanded = !expanded"
    >
      <span class="query-title-wrap">
        <SvgIcon name="search" :size="17" />
        <span>{{ t.queryPanelTitle }}</span>
      </span>
      <SvgIcon :name="expanded ? 'chevron-up' : 'chevron-down'" :size="18" />
    </button>

    <div v-if="expanded" class="query-body">
      <textarea
        v-model="rawInput"
        rows="4"
        class="textarea-control mono"
        :placeholder="t.queryPlaceholder"
      />

      <div class="query-actions">
        <button
          type="button"
          class="btn btn-primary"
          :disabled="querying"
          @click="handleQuery"
        >
          <SvgIcon name="search" :size="15" />
          <span>{{ querying ? '查询中...' : t.queryButton }}</span>
        </button>
        <span class="limit-hint">{{ t.queryLimitHint }}</span>
      </div>

      <div v-if="errorMessage" class="alert-banner alert-error" style="margin-top: 12px">
        <SvgIcon name="alert-circle" :size="17" />
        <span>{{ errorMessage }}</span>
      </div>

      <div v-if="results.length > 0" class="result-table-wrap">
        <table class="result-table">
          <thead>
            <tr>
              <th>卡密编码</th>
              <th>当前状态</th>
              <th>归属业务 / 套餐</th>
              <th>核销时间 / 操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in results" :key="item.cardCode">
              <td class="mono">{{ item.cardCode }}</td>
              <td>
                <span :class="resolveBadgeClass(item)">{{ item.statusLabel }}</span>
              </td>
              <td>
                <template v-if="item.exists">
                  <strong>{{ item.agentName }}</strong>
                  <span class="sub-plan">{{ item.planName }}</span>
                </template>
                <span v-else class="muted-dash">—</span>
              </td>
              <td>
                <span v-if="item.usedAt" class="mono muted-dash">{{ item.usedAt }}</span>
                <button
                  v-else-if="item.redeemable && item.agentCode"
                  type="button"
                  class="btn btn-outline btn-sm"
                  @click="goRedeemCard(item)"
                >
                  <span>去充值</span>
                  <SvgIcon name="arrow-right" :size="14" />
                </button>
                <span v-else class="muted-dash">—</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>
  </section>
</template>

<style scoped>
.query-panel {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.query-header {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: transparent;
  border: none;
  font-family: var(--font-sans);
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  cursor: pointer;
  transition: background-color var(--transition-fast);
}

.query-header:hover {
  background-color: var(--color-bg-subtle);
}

.query-title-wrap {
  display: inline-flex;
  align-items: center;
  gap: 10px;
}

.query-body {
  padding: 0 20px 20px;
  border-top: 1px solid var(--color-border);
  padding-top: 16px;
}

.query-actions {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.limit-hint {
  font-size: 13px;
  color: var(--color-text-muted);
}

.result-table-wrap {
  margin-top: 16px;
  overflow-x: auto;
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}

.result-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
  text-align: left;
}

.result-table th {
  padding: 10px 12px;
  background-color: var(--color-bg-subtle);
  color: var(--color-text-secondary);
  font-weight: 600;
  border-bottom: 1px solid var(--color-border);
  white-space: nowrap;
}

.result-table td {
  padding: 10px 12px;
  border-bottom: 1px solid var(--color-border);
  vertical-align: middle;
}

.result-table tbody tr:last-child td {
  border-bottom: none;
}

.sub-plan {
  display: block;
  font-size: 12px;
  color: var(--color-text-muted);
}

.muted-dash {
  color: var(--color-text-muted);
  font-size: 12px;
}
</style>
