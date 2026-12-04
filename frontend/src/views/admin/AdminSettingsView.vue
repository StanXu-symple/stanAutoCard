<script setup lang="ts">
/**
 * 管理后台门户站点全局设置视图。
 */
import { onMounted, reactive, ref } from 'vue'
import SvgIcon from '@/components/SvgIcon.vue'
import { API_ENDPOINTS } from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'
import type { NavLinkItem, PortalSettingsDto } from '@/types/api'
import { httpRequest } from '@/utils/http'

const portalStore = usePortalStore()
const saving = ref<boolean>(false)
const successMsg = ref<string>('')
const errorMsg = ref<string>('')

const form = reactive<PortalSettingsDto>({
  brandName: '',
  heroTitle: '',
  heroSubtitle: '',
  primaryAgentCode: 'gemini',
  buyCardUrl: '',
  tutorialUrl: '',
  supportUrl: '',
  featureIntroUrl: '',
  footerCopyright: '',
  disclaimerText: '',
  noticeBanner: '',
  navLinks: []
})

async function loadSettings() {
  try {
    const data = await httpRequest<PortalSettingsDto>(API_ENDPOINTS.ADMIN_SETTINGS)
    Object.assign(form, data)
    form.navLinks = data.navLinks ? [...data.navLinks] : []
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '读取站点配置失败'
  }
}

onMounted(loadSettings)

function addNavLink() {
  form.navLinks.push({ label: '', url: '', external: true } as NavLinkItem)
}

function removeNavLink(idx: number) {
  form.navLinks.splice(idx, 1)
}

async function handleSave() {
  saving.value = true
  successMsg.value = ''
  errorMsg.value = ''
  try {
    const cleanLinks = form.navLinks.filter((i) => i.label.trim() && i.url.trim())
    const saved = await httpRequest<PortalSettingsDto>(API_ENDPOINTS.ADMIN_SETTINGS, {
      method: 'PUT',
      body: JSON.stringify({ ...form, navLinks: cleanLinks })
    })
    Object.assign(form, saved)
    await portalStore.fetchOverview(true)
    successMsg.value = '门户全局配置保存成功，前台已实时生效'
  } catch (err) {
    errorMsg.value = err instanceof Error ? err.message : '保存失败'
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <div class="page-head">
      <div>
        <h1>门户站点设置</h1>
        <p>自定义公共门户的品牌文案、外链购卡商城地址（如对接 telegramStoreBot）、客服入口与顶部导航</p>
      </div>
    </div>

    <div v-if="errorMsg" class="alert-banner alert-error" style="margin-bottom: 16px">
      <SvgIcon name="alert-circle" :size="17" />
      <span>{{ errorMsg }}</span>
    </div>
    <div v-if="successMsg" class="alert-banner alert-success" style="margin-bottom: 16px">
      <SvgIcon name="check" :size="17" />
      <span>{{ successMsg }}</span>
    </div>

    <form class="settings-card" @submit.prevent="handleSave">
      <div class="two-col">
        <div>
          <label class="field-label">站点品牌名称</label>
          <input v-model="form.brandName" required class="input-control" />
        </div>
        <div>
          <label class="field-label">默认主推代充模块编码</label>
          <input v-model="form.primaryAgentCode" class="input-control mono" placeholder="gemini" />
        </div>
      </div>

      <div class="form-block">
        <label class="field-label">门户首屏大标题（Hero Title）</label>
        <input v-model="form.heroTitle" required class="input-control" />
      </div>

      <div class="form-block">
        <label class="field-label">门户首屏副标题说明</label>
        <textarea v-model="form.heroSubtitle" rows="2" class="textarea-control" />
      </div>

      <div class="two-col">
        <div>
          <label class="field-label">购卡商城总入口链接（如发卡网 / Telegram 商城链接）</label>
          <input v-model="form.buyCardUrl" class="input-control mono" placeholder="https://shop.example.com" />
        </div>
        <div>
          <label class="field-label">使用教程文档外链</label>
          <input v-model="form.tutorialUrl" class="input-control mono" placeholder="https://docs.example.com" />
        </div>
      </div>

      <div class="two-col">
        <div>
          <label class="field-label">在线客服链接</label>
          <input v-model="form.supportUrl" class="input-control mono" placeholder="https://t.me/your_support" />
        </div>
        <div>
          <label class="field-label">官方权益说明参考链接</label>
          <input v-model="form.featureIntroUrl" class="input-control mono" />
        </div>
      </div>

      <div class="form-block">
        <label class="field-label">顶部全局通知横幅（留空则隐藏）</label>
        <input v-model="form.noticeBanner" class="input-control" placeholder="例如：Gemini Pro 年度套餐卡密现已补货" />
      </div>

      <div class="two-col">
        <div>
          <label class="field-label">页脚版权文案</label>
          <input v-model="form.footerCopyright" class="input-control" />
        </div>
        <div>
          <label class="field-label">权益区域底部免责声明</label>
          <input v-model="form.disclaimerText" class="input-control" />
        </div>
      </div>

      <div class="nav-links-section">
        <div class="nav-head">
          <label class="field-label" style="margin: 0">顶部导航栏扩展链接</label>
          <button type="button" class="btn btn-outline btn-sm" @click="addNavLink">
            <SvgIcon name="plus" :size="14" />
            <span>添加链接</span>
          </button>
        </div>

        <div v-for="(link, idx) in form.navLinks" :key="idx" class="nav-link-row">
          <input v-model="link.label" class="input-control" placeholder="导航标题（如 GPT镜像）" />
          <input v-model="link.url" class="input-control mono" placeholder="https://..." />
          <label class="ext-check">
            <input v-model="link.external" type="checkbox" />
            <span>新窗口</span>
          </label>
          <button type="button" class="btn btn-danger-outline btn-sm" @click="removeNavLink(idx)">
            <SvgIcon name="trash" :size="14" />
          </button>
        </div>
      </div>

      <div style="text-align: right; margin-top: 20px">
        <button type="submit" class="btn btn-primary btn-lg" :disabled="saving">
          <span>{{ saving ? '保存中...' : '保存门户设置' }}</span>
        </button>
      </div>
    </form>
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
.settings-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-6);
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
.nav-links-section {
  border-top: 1px solid var(--color-border);
  padding-top: 16px;
  margin-top: 16px;
}
.nav-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.nav-link-row {
  display: grid;
  grid-template-columns: 180px 1fr auto auto;
  gap: 10px;
  align-items: center;
  margin-bottom: 10px;
}
.ext-check {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  white-space: nowrap;
}
@media (max-width: 768px) {
  .two-col,
  .nav-link-row {
    grid-template-columns: 1fr;
  }
}
</style>
