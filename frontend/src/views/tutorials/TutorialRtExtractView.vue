<script setup lang="ts">
/**
 * 教程合集 — 原生站内「RT 提取教程」视图（/tutorials/rt-extract）。
 * 完整呈现 Google Antigravity RT（Refresh Token）本地提取方法（图形界面 / 命令行）、
 * 安全码页面应对方案、防坑清单与常见问题，所有 2FA 跳转均直连站内原生 2FA 取码站。
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'
import PortalHeader from '@/components/PortalHeader.vue'
import PortalFooter from '@/components/PortalFooter.vue'
import SvgIcon from '@/components/SvgIcon.vue'
import {
  ROUTE_PATHS,
  TUTORIAL_EXTERNAL_LINKS,
  TUTORIAL_MENU_ITEMS,
  TUTORIAL_MENU_LABEL
} from '@/constants/uiConstants'
import { usePortalStore } from '@/stores/portalStore'
import { copyToClipboard } from '@/utils/totp'

interface CliCommandItem {
  id: string
  title: string
  description: string
  command: string
  footnoteHtmlType?: 'npm' | 'windows'
}

const portalStore = usePortalStore()

const copiedCommandId = ref<string>('')
const failedCommandId = ref<string>('')
let copyFeedbackTimer: number | null = null

const cliCommands: readonly CliCommandItem[] = [
  {
    id: 'cli-oauth',
    title: '情况 A：这个账号还没在电脑上登过',
    description: '运行下面命令，会打开浏览器让你登录授权，完成后终端里输出 RT：',
    command: 'npx antigravity-oauth',
    footnoteHtmlType: 'npm'
  },
  {
    id: 'cli-agy',
    title: '情况 B：已经用 agy（Antigravity CLI）登过',
    description: '不用重新授权，登录凭证就存在本地文件里，打开这个文件，里面的 refresh token 就是 RT：',
    command: '~/.gemini/antigravity-cli/antigravity-oauth-token',
    footnoteHtmlType: 'windows'
  },
  {
    id: 'cli-desktop',
    title: '情况 C：已经在 Antigravity 桌面版里登过',
    description: '运行下面命令，直接从桌面版的登录状态里提取 token：',
    command: 'npx @cddchen/antigravityide2api@latest extract-token'
  }
] as const

const pitfallChecklist = [
  {
    title: '用干净的、和账号归属地一致的 IP 提取',
    desc: '提取时开着平时用的稳定线路，不要一会儿一个国家地跳，IP 飘忽最容易触发 Google 风控。'
  },
  {
    title: '不要拿邮箱密码在异地 IP 直接登 Antigravity 客户端',
    desc: '陌生地区 + 新设备直接登录客户端，是触发安全验证甚至锁号的常见原因。提 RT 走上面的授权流程就行。'
  },
  {
    title: 'RT 泄露了，立刻去 Google 账号里撤销',
    desc: '打开 Google 账号的「第三方访问权限」，找到对应授权并移除，旧 RT 立刻失效；之后重新提取一份新的。'
  },
  {
    title: '羊毛号的订阅可能掉',
    desc: '靠优惠、试用等方式开通的订阅有被回收的可能，RT 提出来了也不保证订阅一直在，心里有数。'
  },
  {
    title: '复制 RT 时别少字符',
    desc: 'RT 很长，复制后检查开头是 1//、中间没有空格或换行。少一位、断一截，平台那边就会报无效。'
  }
] as const

const faqItems = [
  {
    q: '提完的 RT 发给谁？',
    a: '只发给真正要用的平台或对接方，私下发。不要发群里、不要截图带 RT 发朋友圈或论坛。'
  },
  {
    q: '提 RT 会不会把账号弄封？',
    a: '正常授权提取本身是常规操作，风险主要来自异地 IP 登录、频繁换 IP 这类异常行为。按防坑清单做，能避开大多数情况。'
  },
  {
    q: '换了电脑还要重新提吗？',
    a: 'RT 本身长期有效，换电脑把 RT 导入新工具即可（方法一第 6 步）。除非你主动撤销授权或改了账号安全设置，否则不用重提。'
  },
  {
    q: '还是提不出来怎么办？',
    a: '先确认登录的是正确的账号、IP 稳定、验证码没过期。还不行就把卡住的那一步截图（注意遮住 RT 和密码）发给客服看。'
  }
] as const

onMounted(() => {
  const brand = portalStore.overview?.brandName || 'StanAutoCard'
  document.title = `RT 提取教程 · ${TUTORIAL_MENU_LABEL} · ${brand}`
})

onBeforeUnmount(() => {
  if (copyFeedbackTimer !== null) {
    window.clearTimeout(copyFeedbackTimer)
    copyFeedbackTimer = null
  }
})

function scrollToSection(sectionId: string) {
  const el = document.getElementById(sectionId)
  if (!el) return
  el.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

async function handleCopyCommand(id: string, command: string) {
  if (copyFeedbackTimer !== null) {
    window.clearTimeout(copyFeedbackTimer)
    copyFeedbackTimer = null
  }
  copiedCommandId.value = ''
  failedCommandId.value = ''

  const ok = await copyToClipboard(command)
  if (ok) {
    copiedCommandId.value = id
  } else {
    failedCommandId.value = id
  }

  copyFeedbackTimer = window.setTimeout(() => {
    copiedCommandId.value = ''
    failedCommandId.value = ''
    copyFeedbackTimer = null
  }, 2000)
}
</script>

<template>
  <div class="tutorial-shell">
    <PortalHeader />

    <main class="tutorial-main">
      <div class="guide-container">
        <!-- 顶部教程合集面包屑与快捷切换条 -->
        <div class="subnav-bar" aria-label="教程合集导航">
          <div class="subnav-breadcrumb">
            <SvgIcon name="book" :size="15" />
            <span>{{ TUTORIAL_MENU_LABEL }}</span>
          </div>
          <div class="subnav-pills">
            <router-link
              v-for="item in TUTORIAL_MENU_ITEMS"
              :key="item.key"
              :to="item.path"
              class="subnav-pill"
              :class="{ active: item.path === ROUTE_PATHS.TUTORIAL_RT_EXTRACT }"
            >
              <SvgIcon :name="item.icon" :size="14" />
              <span>{{ item.title }}</span>
            </router-link>
          </div>
        </div>

        <!-- 极简高对比度深色 Hero 卡片 -->
        <header class="guide-hero">
          <p class="hero-kicker mono">GOOGLE ANTIGRAVITY</p>
          <h1 class="hero-title">在自己电脑上提取 RT</h1>
          <p class="hero-lead">
            RT（Refresh Token）不用交给任何网站代提。按下面任一方法，在你自己的电脑上登录授权一次，就能拿到那串以
            <code class="hero-inline-code mono">1//</code>
            开头的长凭证。
          </p>
          <div class="rt-sample mono">
            <span class="rt-sample-token">1//0gXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXxXx</span>
            <span class="rt-sample-note">← 长这样，一整串，不要截断</span>
          </div>
        </header>

        <!-- 安全警示 + 场景快速导览 -->
        <section class="intro-section" aria-label="安全须知与方法选择">
          <div class="alert-banner alert-error danger-callout" role="note">
            <SvgIcon name="alert-circle" :size="19" />
            <div>
              <strong class="danger-title">先记住：RT 等于账号钥匙</strong>
              <p class="danger-body">
                谁拿到 RT，谁就能以你的账号身份调用 Antigravity。它只发给真正要用的平台，绝不贴群、绝不发给陌生人，也不要填进任何来路不明的网页。提取全程在你自己电脑上完成，不需要把账号密码交给别人。
              </p>
            </div>
          </div>

          <div class="route-cards">
            <button type="button" class="route-card" @click="scrollToSection('gui')">
              <strong>没装过任何工具</strong>
              <span class="route-desc">装图形界面工具，点几下鼠标完成授权。</span>
              <span class="route-go">
                <span>方法一（推荐）</span>
                <SvgIcon name="arrow-down" :size="14" />
              </span>
            </button>

            <button type="button" class="route-card" @click="scrollToSection('cli')">
              <strong>习惯用命令行</strong>
              <span class="route-desc">一条 npx 命令重新授权，或读已有登录的 token。</span>
              <span class="route-go">
                <span>方法二</span>
                <SvgIcon name="arrow-down" :size="14" />
              </span>
            </button>

            <button type="button" class="route-card" @click="scrollToSection('stuck')">
              <strong>登录卡在安全码页</strong>
              <span class="route-desc">Google 让你扫码或输验证码时这样过。</span>
              <span class="route-go">
                <span>看这里</span>
                <SvgIcon name="arrow-down" :size="14" />
              </span>
            </button>
          </div>
        </section>

        <!-- 方法一：图形界面工具 -->
        <section id="gui" class="guide-section">
          <div class="section-heading">
            <h2>方法一：图形界面工具</h2>
            <span class="badge badge-success">推荐</span>
          </div>
          <p class="section-lede">
            用开源的 Antigravity-Manager，在本地完成 OAuth 授权，token 保存在你自己的电脑上。
          </p>

          <div class="surface-card">
            <ol class="timeline-steps">
              <li>
                <span class="timeline-num mono">1</span>
                <div class="timeline-body">
                  <h3>下载安装 Antigravity-Manager</h3>
                  <p>到 GitHub 仓库的 Releases 里下对应系统的安装包（Windows / macOS / Linux 都有），装好打开。</p>
                  <a
                    :href="TUTORIAL_EXTERNAL_LINKS.ANTIGRAVITY_MANAGER_GITHUB"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="btn btn-primary btn-sm step-action-btn"
                  >
                    <span>打开 GitHub 仓库</span>
                    <SvgIcon name="external-link" :size="14" />
                  </a>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">2</span>
                <div class="timeline-body">
                  <h3>进 Accounts，点「+」添加账号</h3>
                  <p>打开左侧的 <strong>Accounts</strong>（账号）页面，点右上角的 <strong>+</strong>。</p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">3</span>
                <div class="timeline-body">
                  <h3>选 OAuth 方式</h3>
                  <p>添加方式里选 <strong>OAuth</strong>，工具会自动打开浏览器，跳到 Google 登录页。</p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">4</span>
                <div class="timeline-body">
                  <h3>在浏览器里登录并授权</h3>
                  <p>
                    用要提取的那个 Google 账号登录，点同意授权。如果卡在安全码页面，先看下面
                    <button
                      type="button"
                      class="inline-anchor-btn"
                      @click="scrollToSection('stuck')"
                    >
                      「登录卡在安全码页」
                    </button>
                    一节。
                  </p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">5</span>
                <div class="timeline-body">
                  <h3>等工具自动保存</h3>
                  <p>
                    授权完成后浏览器会回调到本地，工具自动换取并保存 token，账号出现在列表里就是成功了。RT 就在这个账号的详情里，复制时确认是完整的
                    <code class="inline-code mono">1//</code>
                    开头一整串。
                  </p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">6</span>
                <div class="timeline-body">
                  <h3>（已有 RT 时）直接导入</h3>
                  <p>
                    手里已经有 RT 的，不用重新授权：在 <strong>Refresh Token</strong> 页把 RT 粘贴导入即可。账号类型保持
                    <strong>Personal（个人）</strong>，不要改成其他类型。
                  </p>
                </div>
              </li>
            </ol>
          </div>
        </section>

        <!-- 方法二：命令行 -->
        <section id="cli" class="guide-section">
          <div class="section-heading">
            <h2>方法二：命令行</h2>
            <span class="badge">需要 Node.js</span>
          </div>
          <p class="section-lede">
            按你现在的登录状态选一种。命令点右边按钮即可复制，粘到终端（Windows 用 PowerShell 或 CMD，macOS / Linux 用终端）里回车。
          </p>

          <div class="cli-cards">
            <article v-for="item in cliCommands" :key="item.id" class="surface-card cli-card">
              <h3 class="cli-title">
                <SvgIcon name="terminal" :size="16" />
                <span>{{ item.title }}</span>
              </h3>
              <p class="cli-desc">{{ item.description }}</p>

              <div class="cmd-box">
                <code class="cmd-code mono">{{ item.command }}</code>
                <button
                  type="button"
                  class="cmd-copy-btn"
                  :class="{
                    copied: copiedCommandId === item.id,
                    failed: failedCommandId === item.id
                  }"
                  @click="handleCopyCommand(item.id, item.command)"
                >
                  <SvgIcon :name="copiedCommandId === item.id ? 'check' : 'copy'" :size="14" />
                  <span>
                    {{
                      copiedCommandId === item.id
                        ? '已复制'
                        : failedCommandId === item.id
                          ? '复制失败'
                          : '复制'
                    }}
                  </span>
                </button>
              </div>

              <p v-if="item.footnoteHtmlType === 'npm'" class="cli-footnote">
                包的说明页：
                <a
                  :href="TUTORIAL_EXTERNAL_LINKS.ANTIGRAVITY_OAUTH_NPM"
                  target="_blank"
                  rel="noopener noreferrer"
                  class="text-ext-link"
                >
                  <span>npm · antigravity-oauth</span>
                  <SvgIcon name="external-link" :size="13" />
                </a>
              </p>

              <p v-else-if="item.footnoteHtmlType === 'windows'" class="cli-footnote">
                Windows 上 <code class="inline-code mono">~</code> 是你的用户目录（如
                <code class="inline-code mono">C:\Users\你的用户名</code>），其余路径一样。
              </p>
            </article>
          </div>
        </section>

        <!-- 登录卡在安全码页怎么办 -->
        <section id="stuck" class="guide-section">
          <div class="section-heading">
            <h2>登录卡在安全码页怎么办</h2>
          </div>
          <p class="section-lede">
            授权登录时 Google 有时会要求扫码或输入验证码，按下面走就能改用 2FA 密钥取码。
          </p>

          <div class="surface-card">
            <ol class="timeline-steps">
              <li>
                <span class="timeline-num mono">1</span>
                <div class="timeline-body">
                  <h3>点「试试其他方式」</h3>
                  <p>在安全码页面点 <strong>Try another way / 试试其他方式</strong>。</p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">2</span>
                <div class="timeline-body">
                  <h3>选「从 Google 身份验证器应用获取验证码」</h3>
                  <p>在方式列表里选这一项，页面会变成输入 6 位数字验证码。</p>
                </div>
              </li>

              <li>
                <span class="timeline-num mono">3</span>
                <div class="timeline-body">
                  <h3>用 2FA 密钥取 6 位码填进去</h3>
                  <p>
                    打开站内取码站，粘贴账号的 2FA 密钥，得到当前 6 位码，填回登录页即可。验证码 30 秒一换，填的时候别拖太久。
                  </p>
                  <router-link :to="ROUTE_PATHS.TUTORIAL_2FA" class="btn btn-primary btn-sm step-action-btn">
                    <SvgIcon name="shield" :size="15" />
                    <span>打开 2FA 取码站</span>
                    <SvgIcon name="arrow-right" :size="14" />
                  </router-link>
                </div>
              </li>
            </ol>
          </div>
        </section>

        <!-- 防坑清单 -->
        <section class="guide-section">
          <div class="section-heading">
            <h2>防坑清单</h2>
          </div>
          <p class="section-lede">提取本身不难，翻车基本都翻在这几件事上。</p>

          <div class="surface-card">
            <ul class="checklist">
              <li v-for="item in pitfallChecklist" :key="item.title">
                <span class="check-icon-box" aria-hidden="true">
                  <SvgIcon name="check" :size="15" />
                </span>
                <div>
                  <strong>{{ item.title }}</strong>
                  <span>{{ item.desc }}</span>
                </div>
              </li>
            </ul>
          </div>
        </section>

        <!-- 常见问题 -->
        <section class="guide-section">
          <div class="section-heading">
            <h2>常见问题</h2>
          </div>

          <div class="surface-card">
            <dl class="faq-list">
              <div v-for="item in faqItems" :key="item.q" class="faq-item">
                <dt>{{ item.q }}</dt>
                <dd>{{ item.a }}</dd>
              </div>
            </dl>
          </div>
        </section>

        <!-- 底部工具链接汇总 -->
        <div class="guide-tools-footer">
          <p class="tools-links-row">
            <span>工具链接：</span>
            <a
              :href="TUTORIAL_EXTERNAL_LINKS.ANTIGRAVITY_MANAGER_GITHUB"
              target="_blank"
              rel="noopener noreferrer"
              class="text-ext-link"
            >
              <span>Antigravity-Manager（GitHub）</span>
              <SvgIcon name="external-link" :size="12" />
            </a>
            <span class="sep" aria-hidden="true">·</span>
            <a
              :href="TUTORIAL_EXTERNAL_LINKS.ANTIGRAVITY_OAUTH_NPM"
              target="_blank"
              rel="noopener noreferrer"
              class="text-ext-link"
            >
              <span>antigravity-oauth（npm）</span>
              <SvgIcon name="external-link" :size="12" />
            </a>
            <span class="sep" aria-hidden="true">·</span>
            <router-link :to="ROUTE_PATHS.TUTORIAL_2FA" class="text-ext-link">
              <span>2FA 取码站</span>
            </router-link>
          </p>
          <p class="tools-safety-note">
            账号密码和 RT 只在你自己电脑上操作，不要提交到任何网页表单里。
          </p>
        </div>
      </div>
    </main>

    <PortalFooter />
  </div>
</template>

<style scoped>
.tutorial-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  background-color: var(--color-bg-subtle);
}

.tutorial-main {
  flex: 1;
  padding: var(--space-8) var(--space-4) var(--space-16);
}

.guide-container {
  width: 100%;
  max-width: 820px;
  margin: 0 auto;
}

.subnav-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  flex-wrap: wrap;
  margin-bottom: var(--space-6);
  padding-bottom: var(--space-4);
  border-bottom: 1px solid var(--color-border);
}

.subnav-breadcrumb {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-secondary);
}

.subnav-pills {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 3px;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-md);
}

.subnav-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 5px 12px;
  border-radius: var(--radius-sm);
  font-size: 13px;
  font-weight: 500;
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: background-color var(--transition-fast), color var(--transition-fast);
}

.subnav-pill:hover {
  color: var(--color-text-primary);
}

.subnav-pill.active {
  background-color: var(--color-bg);
  color: var(--color-text-primary);
  font-weight: 600;
  box-shadow: 0 1px 2px rgba(9, 9, 11, 0.05);
}

.guide-hero {
  background-color: var(--color-primary);
  color: #ffffff;
  border: 1px solid var(--color-primary);
  border-radius: var(--radius-xl);
  padding: var(--space-8);
  margin-bottom: var(--space-6);
}

.hero-kicker {
  margin: 0 0 10px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.12em;
  color: #a1a1aa;
}

.hero-title {
  margin: 0 0 12px;
  font-size: clamp(1.75rem, 4vw, 2.35rem);
  font-weight: 700;
  line-height: 1.2;
  letter-spacing: -0.03em;
}

.hero-lead {
  margin: 0 0 var(--space-6);
  font-size: 15px;
  line-height: 1.7;
  color: #d4d4d8;
  max-width: 640px;
}

.hero-inline-code {
  background-color: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.18);
  border-radius: var(--radius-sm);
  padding: 1px 6px;
  font-size: 13px;
  color: #ffffff;
}

.rt-sample {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  padding: 12px 16px;
  border-radius: var(--radius-md);
  background-color: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.14);
  font-size: 13px;
  word-break: break-all;
}

.rt-sample-token {
  color: #f4f4f5;
}

.rt-sample-note {
  font-family: var(--font-sans);
  color: #a1a1aa;
  font-size: 12.5px;
}

.intro-section {
  margin-bottom: var(--space-12);
}

.danger-callout {
  padding: 16px 18px;
  border-radius: var(--radius-lg);
  margin-bottom: var(--space-4);
}

.danger-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  margin-bottom: 4px;
}

.danger-body {
  margin: 0;
  font-size: 14px;
  line-height: 1.65;
}

.route-cards {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: var(--space-4);
}

.route-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  padding: 18px;
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  text-align: left;
  font-family: var(--font-sans);
  cursor: pointer;
  transition: border-color var(--transition-fast), background-color var(--transition-fast);
}

.route-card:hover {
  border-color: var(--color-border-strong);
  background-color: var(--color-bg);
}

.route-card strong {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.route-desc {
  font-size: 13.5px;
  line-height: 1.55;
  color: var(--color-text-secondary);
  flex: 1;
}

.route-go {
  margin-top: 6px;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  font-weight: 600;
  color: var(--color-text-primary);
}

.guide-section {
  margin-bottom: var(--space-12);
  scroll-margin-top: 84px;
}

.section-heading {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.section-heading h2 {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: -0.02em;
  color: var(--color-text-primary);
}

.section-lede {
  margin: 0 0 var(--space-4);
  font-size: 14.5px;
  line-height: 1.65;
  color: var(--color-text-secondary);
}

.surface-card {
  background-color: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-xl);
  padding: var(--space-6);
}

.timeline-steps {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}

.timeline-steps li {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: var(--space-4);
  padding-bottom: 22px;
}

.timeline-steps li:last-child {
  padding-bottom: 0;
}

.timeline-steps li:not(:last-child)::before {
  content: '';
  position: absolute;
  left: 14px;
  top: 32px;
  bottom: 4px;
  width: 1px;
  background-color: var(--color-border);
}

.timeline-num {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background-color: var(--color-primary);
  color: #ffffff;
  font-size: 13px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  position: relative;
  z-index: 1;
}

.timeline-body {
  flex: 1;
  min-width: 0;
  padding-top: 2px;
}

.timeline-body h3 {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-primary);
}

.timeline-body p {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.65;
  color: var(--color-text-secondary);
}

.timeline-body strong {
  color: var(--color-text-primary);
}

.step-action-btn {
  margin-top: 12px;
}

.inline-code {
  font-size: 13px;
  background-color: var(--color-surface-muted);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-sm);
  padding: 1px 6px;
  color: var(--color-text-primary);
}

.inline-anchor-btn {
  border: none;
  background: transparent;
  padding: 0;
  font: inherit;
  color: var(--color-text-primary);
  font-weight: 600;
  text-decoration: underline;
  text-underline-offset: 3px;
  cursor: pointer;
}

.cli-cards {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
}

.cli-card {
  padding: var(--space-6);
}

.cli-title {
  margin: 0 0 6px;
  font-size: 16px;
  font-weight: 700;
  color: var(--color-text-primary);
  display: flex;
  align-items: center;
  gap: 8px;
}

.cli-desc {
  margin: 0 0 12px;
  font-size: 14.5px;
  color: var(--color-text-secondary);
}

.cmd-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--space-3);
  padding: 12px 14px;
  border-radius: var(--radius-md);
  background-color: #18181b;
  color: #f4f4f5;
}

.cmd-code {
  font-size: 13.5px;
  line-height: 1.5;
  overflow-x: auto;
  word-break: break-all;
}

.cmd-copy-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: var(--radius-sm);
  border: 1px solid rgba(255, 255, 255, 0.2);
  background-color: rgba(255, 255, 255, 0.08);
  color: #ffffff;
  font-family: var(--font-sans);
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  flex-shrink: 0;
  transition: background-color var(--transition-fast), border-color var(--transition-fast);
}

.cmd-copy-btn:hover {
  background-color: rgba(255, 255, 255, 0.16);
  border-color: rgba(255, 255, 255, 0.35);
}

.cmd-copy-btn.copied {
  background-color: #15803d;
  border-color: #15803d;
}

.cmd-copy-btn.failed {
  background-color: #b91c1c;
  border-color: #b91c1c;
}

.cli-footnote {
  margin: 10px 0 0;
  font-size: 13.5px;
  color: var(--color-text-secondary);
}

.text-ext-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--color-text-primary);
  font-weight: 500;
  text-decoration: underline;
  text-underline-offset: 3px;
}

.checklist {
  list-style: none;
  margin: 0;
  padding: 0;
}

.checklist li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 14px 0;
  border-bottom: 1px solid var(--color-border);
}

.checklist li:first-child {
  padding-top: 0;
}

.checklist li:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.check-icon-box {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background-color: var(--color-success-bg);
  border: 1px solid var(--color-success-border);
  color: var(--color-success);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  margin-top: 2px;
}

.checklist strong {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: var(--color-text-primary);
  margin-bottom: 3px;
}

.checklist span {
  display: block;
  font-size: 14px;
  line-height: 1.6;
  color: var(--color-text-secondary);
}

.faq-list {
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.faq-item {
  padding-bottom: 18px;
  border-bottom: 1px solid var(--color-border);
}

.faq-item:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.faq-item dt {
  font-size: 15px;
  font-weight: 700;
  color: var(--color-text-primary);
  margin-bottom: 6px;
}

.faq-item dd {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.65;
  color: var(--color-text-secondary);
}

.guide-tools-footer {
  border-top: 1px solid var(--color-border);
  padding-top: var(--space-4);
  font-size: 13.5px;
  color: var(--color-text-muted);
}

.tools-links-row {
  margin: 0 0 6px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.sep {
  color: var(--color-border);
}

.tools-safety-note {
  margin: 0;
}

@media (max-width: 768px) {
  .route-cards {
    grid-template-columns: 1fr;
  }
  .guide-hero {
    padding: var(--space-6);
  }
}

@media (max-width: 600px) {
  .tutorial-main {
    padding: var(--space-6) var(--space-4) var(--space-12);
  }
  .surface-card,
  .cli-card {
    padding: var(--space-4);
  }
  .cmd-box {
    flex-direction: column;
    align-items: stretch;
  }
  .cmd-copy-btn {
    justify-content: center;
  }
}
</style>
