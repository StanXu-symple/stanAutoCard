<script setup lang="ts">
/**
 * 公共门户与教程页面复用的极简页脚组件。
 */
import { computed } from 'vue'
import { usePortalStore } from '@/stores/portalStore'

const portalStore = usePortalStore()
const overview = computed(() => portalStore.overview)
</script>

<template>
  <footer class="site-footer">
    <div class="footer-container footer-inner">
      <span>{{ overview?.footerCopyright || '© 2026 StanAutoCard · 官方正规渠道自助代充门户' }}</span>
      <span class="footer-tagline">官方渠道 · 免密安全 · 即时核销</span>
    </div>
  </footer>
</template>

<style scoped>
.site-footer {
  border-top: 1px solid var(--color-border);
  background-color: var(--color-bg);
  padding: var(--space-6) 0;
  font-size: 13px;
  color: var(--color-text-muted);
}

.footer-container {
  width: 100%;
  max-width: var(--container-portal);
  margin: 0 auto;
  padding: 0 var(--space-6);
}

.footer-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--space-3);
}

@media (max-width: 768px) {
  .footer-container {
    padding: 0 var(--space-4);
  }
}
</style>
