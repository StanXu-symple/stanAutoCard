# StanAutoCard 全局设计系统主规范（UI/UX Pro Max · Minimalist）

> **检索优先级规则：** 构建具体页面时，优先检查 `design-system/stanautocard/pages/[page-name].md`。
> 若存在对应页面覆盖规范，则以其规则覆盖本主规范中的差异项；否则严格遵循本主规范。

---

- **项目名称：** StanAutoCard（卡密自动核销与多业务 AI 代充门户系统）
- **设计技能来源：** `.agent/skills/ui-ux-pro-max`（Style: `Minimalism & Swiss Style` / `Swiss Modernism 2.0`）
- **前端技术栈：** Vue 3（`<script setup lang="ts">`）+ Pinia + Vue Router + 原生语义化 CSS 变量体系
- **核心设计哲学：** 极简主义（Minimalist）—— 充足留白、几何网格秩序、高对比度中性色基底、单一克制强调色、无多余装饰与渐变噪点、全矢量线性图标。

---

## 一、全局色彩令牌（Color Tokens）

严禁使用高饱和度霓虹渐变或杂乱彩色徽章，依靠中性灰阶层次与精准语义色传递状态：

| 语义角色 | Hex 色值 | CSS 变量名 | 使用场景说明 |
|----------|----------|------------|--------------|
| 页面主背景 | `#FFFFFF` | `--color-bg` | 门户主页、核心卡片内部底色 |
| 次级画布背景 | `#FAFAFA` | `--color-bg-subtle` | 代充工作台背景、后台内容区画布、代码块/输入框底色 |
| 悬浮层表面 | `#F4F4F5` | `--color-surface-muted` | 次要胶囊标签、分段控制器底槽、表头背景 |
| 主文本色 | `#09090B` | `--color-text-primary` | 标题、核心正文、表单输入文字（对比度 > 15:1，满足 WCAG AAA） |
| 次级正文色 | `#52525B` | `--color-text-secondary` | 副标题、辅助说明、列表正文（对比度 > 7:1） |
| 弱化提示色 | `#71717A` | `--color-text-muted` | 占位符、时间戳、脚注说明（对比度 >= 4.6:1） |
| 主行动/强调色 | `#18181B` | `--color-primary` | 主按钮、当前激活步骤圆环、选中态导航胶囊 |
| 主色悬停态 | `#27272A` | `--color-primary-hover` | 主按钮悬停反馈 |
| 品牌辅助焦点色 | `#2563EB` | `--color-accent` | 焦点外轮廓环、进行中状态指示、外链高亮 |
| 常规分割边框 | `#E4E4E7` | `--color-border` | 卡片 1px 细边框、分割线、输入框默认边框 |
| 强强调边框 | `#18181B` | `--color-border-strong` | 激活步骤卡片、选中套餐卡片边框 |
| 成功语义色 | `#15803D` | `--color-success` | 卡密有效、代充核销完成（配合浅底 `#F0FDF4`） |
| 警告语义色 | `#B45309` | `--color-warning` | 处理中、人工复核提示（配合浅底 `#FFFBEB`） |
| 危险语义色 | `#B91C1C` | `--color-danger` | 卡密无效、充值异常、冻结状态（配合浅底 `#FEF2F2`） |

---

## 二、字体排印与层级（Typography）

采用现代无衬线字体构建瑞士网格层级，卡密、批次号、任务单号与 Token 输入框统一使用等宽字体：

- **标题与正文字体栈：** `'Inter', -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Noto Sans SC', 'Microsoft YaHei', sans-serif`（`--font-sans`）
- **卡密与凭据等宽字体栈：** `'JetBrains Mono', 'SFMono-Regular', Menlo, Monaco, Consolas, monospace`（`--font-mono`）

| 层级 | 字号 | 字重 | 行高 | 字距 | 适用位置 |
|------|------|------|------|------|----------|
| Hero 主标题 | `clamp(2rem, 4vw, 3rem)` | `700` | `1.15` | `-0.03em` | 门户首屏主标题 |
| 区块标题 H2 | `1.5rem`（24px） | `600` | `1.3` | `-0.02em` | 权益方案标题、工作台主标题 |
| 卡片标题 H3 | `1.125rem`（18px） | `600` | `1.4` | `-0.01em` | 步骤卡片标题、后台模块标题 |
| 标准正文 | `0.9375rem`（15px） | `400` | `1.6` | `0` | 说明文案、FAQ 内容、表格单元格 |
| 辅助标签 | `0.8125rem`（13px） | `500` | `1.4` | `0.01em` | 表单标签、状态徽章、页脚声明 |

---

## 三、8px 数学间距与网格系统（Spacing & Grid）

- **基础单位：** `8px`
- **间距阶梯：**
  - `--space-1`: `4px`（紧凑内联间距）
  - `--space-2`: `8px`（图标与文字间距）
  - `--space-3`: `12px`（表单控件内边距）
  - `--space-4`: `16px`（标准组件间距）
  - `--space-6`: `24px`（卡片标准内边距）
  - `--space-8`: `32px`（区块内部栅格间距）
  - `--space-12`: `48px`（页面纵向区块间距）
  - `--space-16`: `64px`（门户 Hero 上下留白）
- **容器最大宽度：**
  - 门户首页：`1120px`（`--container-portal`）
  - 三步代充工作台：`760px`（`--container-workbench`，聚焦单任务流减少视觉干扰）
  - 管理后台：`1280px`（`--container-admin`）
- **圆角规范：** 克制微圆角（按钮/输入框 `8px`，卡片 `12px`，模态框 `16px`，胶囊标签 `9999px`）。
- **阴影规范：** 默认使用 `1px solid var(--color-border)` 替代厚重投影；仅模态框与悬浮下拉菜单使用极轻阴影 `0 12px 32px rgba(9, 9, 11, 0.08)`。

---

## 三、交互与反模式禁令（UI/UX Pro Max 强制检查项）

1. **严禁 Emoji 充当 UI 图标：** 全站所有导航、特性、步骤、状态、操作按钮一律使用统一 `24x24` `viewBox` 线性 SVG 图标（Lucide 风格，线宽 `1.75`）。
2. **明确指针与悬停反馈：** 所有可点击按钮、链接、折叠手风琴、可切换卡片必须声明 `cursor: pointer`，并使用 `180ms cubic-bezier(0.16, 1, 0.3, 1)` 平滑过渡颜色或边框，禁止使用导致布局抖动的 `scale` 放大动画。
3. **单一主行动点（Single Primary CTA）：** 每个视图区块只保留一个实心深色主按钮，次要操作一律采用浅色描边按钮或纯文本链式按钮。
4. **键盘可访问性与动效降级：** 所有表单与按钮具备清晰 `:focus-visible` 焦点环，全局样式支持 `@media (prefers-reduced-motion: reduce)`。
5. **响应式断点覆盖：** 完整适配 `375px`（手机）、`768px`（平板）、`1024px`（桌面）、`1440px`（宽屏），移动端严禁出现横向滚动条。
