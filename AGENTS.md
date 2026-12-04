# AGENTS.md — StanAutoCard 全局开发与架构记忆规范

本文档为 **StanAutoCard（卡密自动核销与多业务 AI 代充门户系统）** 的最高优先级工程规范与全局记忆，所有参与本仓库新增、重构、排障与部署的开发者及 AI Agent 均须严格遵守。

---

## 一、项目定位与业务边界

1. **核心业务模式：**
   - 本项目定位为**卡密核销自动代充与多产品线门户系统**（参考 `https://gmn.gptai.cc/` 门户与三步自助代充交互体验）。
   - **前台门户与自助代充端：** 提供极简主义（Minimalist）多业务门户首页、外链购卡引导（可无缝衔接独立发卡机器人/发卡网如 `telegramStoreBot`）、三步式自助核销代充工作台（`1. 验证充值码` → `2. 绑定账号/提交凭据` → `3. 自动执行代充与实时进度追踪`）以及最高 100 张卡密的批量状态查询面板。
   - **管理后台与回调端：** 提供管理员安全鉴权（支持首次登录强制修改初始密码）、数据概览仪表盘、多业务代充套餐档位管理、卡密批量生成/批量导入/导出/冻结/重置、代充任务流水审计与人工重试、Agent 模块启停与加密上游通道配置、门户全局文案与导航配置，以及上游异步回调接口。
2. **防吞卡幂等安全红线：**
   - 卡密验证（步骤 1）仅校验有效性并返回关联套餐，不消耗卡密；
   - 提交代充（步骤 3）时通过数据库乐观锁/原子状态流转将卡密置为 `RECHARGING`；
   - 仅当对应 Agent 模块确认充值成功时，卡密才终态流转为 `USED`；若上游返回失败或网络异常，卡密流转为 `FAILED`（允许用户修正凭据后重新发起核销，或由管理员一键重置），严禁异常吞卡。

---

## 二、技术栈与模块化分层架构

### 1. 技术选型
- **前端：** Vue 3（Composition API `<script setup lang="ts">`）+ Vite + TypeScript + Pinia + Vue Router，UI 设计体系接入 `.agent/skills/ui-ux-pro-max` 并锁定 **Minimalist（Minimalism & Swiss Style）** 风格。
- **后端：** JDK 17 + Spring Boot 3.3.x + Spring Data JPA（Hibernate Community Dialects SQLite）+ SQLite（WAL 并发读写模式）。
- **部署与持续交付：** 单容器双端口 Nginx + Spring Boot 进程编排、GitHub Actions 自动构建测试并发布 GHCR 镜像、深度集成 `kejilion.sh`（支持 `bash kejilion.sh app stanAutoCard` 选择 `1` 安装、`2` 无损更新、`3` 卸载及 `9` 关联多域名访问）。

### 2. 后端 Maven 多模块职责分离（强制）
代充流程服务必须严格遵循面向接口的模块化拆分，严禁在主服务模块硬编码具体业务的代充逻辑：
- **`agent-common`（抽象契约与调度管理层）：**
  - 定义统一的代充服务 SPI 接口 `RechargeAgent`（元信息声明、动态凭据表单字段定义 `CredentialFieldSpec`、凭据合法性预检、执行代充流程、异步回调解析、健康检查）；
  - 提供统一的 `RechargeAgentManager` 注册表与通用可配置实现 `GenericConfigurableRechargeAgent`，既自动纳管 Classpath 中的内置模块，也支持管理后台零代码动态新增代充类型并配置路由跳转（如 `/recharge/gemini`、`/recharge/claude`）；
  - 不依赖任何具体上游代充业务代码，也不依赖 Web 控制层。
- **`gemini-agent`（Google Gemini 代充实现模块）：**
  - 仅依赖 `agent-common`；
  - 实现 `GeminiRechargeAgent`，内置可插拔双驱动：**`SANDBOX`（沙箱全流程模拟驱动）** 与 **`HTTP_REMOTE`（通用远程 HTTP 上游 API 驱动）**，负责 Gemini Pro / Ultra 取号 Token 预检、订阅资格核验与代充执行。
- **`gpt-agent`（OpenAI GPT 代充扩展样板模块）：**
  - 仅依赖 `agent-common`；
  - 实现 `GptRechargeAgent`，同样支持 `SANDBOX` 与 `HTTP_REMOTE` 双驱动，负责 ChatGPT Session JSON / AccessToken 预检与 Plus / Pro 代充执行，作为未来扩展更多代充模块（如 Claude、Cursor 等）的标准参考实现。
- **`auto-card-server`（主服务与持久化编排模块）：**
  - 聚合挂载 `agent-common`、`gemini-agent`、`gpt-agent`；
  - 负责 SQLite 数据存储、AES-256-GCM 敏感通道密钥加解密、卡密库存生命周期、异步代充任务调度、管理后台鉴权与前后台双端口区域安全隔离。

### 3. 单容器双前端包 + 双端口双向物理隔离模型
前端构建阶段拆分为两套完全独立的静态产物（`dist/portal` 与 `dist/admin`），配合双端口 Nginx 与后端 `GatewayZoneInterceptor` 实现彻底双向物理隔离：
- **容器端口 `8080`（宿主机默认 `18083`）— 前台门户与自助代充专用端口：**
  - 仅挂载 `dist/portal`（仅包含门户首页 `/` 与代充工作台 `/recharge/:agentCode` 组件，不含任何后台源码）；
  - Nginx 仅开放 `/api/health` 与 `/api/public/**`（注入受信任区域头 `PUBLIC`），物理屏蔽所有后台路径、`/api/admin/**` 与 `/api/callback/**`（直接返回 `404`）。
- **容器端口 `8081`（宿主机默认 `18084`）— 独立管理后台与上游回调专用端口：**
  - 仅挂载 `dist/admin`（根路径 `/` 直接承载管理控制台与 `/login`、`/dashboard` 等路由，无需手动拼接 `/admin`，同时完全不含门户与卡充页面组件）；
  - Nginx 仅开放 `/api/health`、`/api/admin/**` 与 `/api/callback/**`（注入受信任区域头 `ADMIN`），物理屏蔽 `/recharge/*` 与 `/api/public/**`；
  - Spring Boot 后端通过 `GatewayZoneInterceptor` 执行双向区域二次校验（`PUBLIC` 禁调管理/回调，`ADMIN` 禁调公共门户 API）。

---

## 三、全中文注释规范（强制）

本项目面向中文团队长期维护，**所有新增与修改的源码、配置、SQL、脚本与文档均须遵守全中文注释规范**：
1. 所有 Java 类、接口、枚举、Record、公共/核心私有方法均必须编写清晰的中文 Javadoc 注释，关键状态流转与安全校验逻辑须附带中文行内注释；
2. 所有 Vue 组件、TypeScript 类型、Pinia Store、路由守卫与工具模块均须编写中文文件头及函数注释；
3. `pom.xml`、`application.yml`、`schema.sql`、`Dockerfile`、`docker-compose.yml`、`docker/nginx.conf`、`docker/entrypoint.sh`、GitHub Actions 配置及 `kejilion` 部署脚本均须包含完整中文说明注释。

---

## 四、常量类设计原则与职责矩阵（强制）

为彻底杜绝代码中散落魔法字符串与魔法数字，同时防止出现难以维护的“上帝常量类”，全仓代码必须严格遵守以下常量与枚举设计规范：

### 1. 全量硬编码字符串与阈值常量化
- 业务服务、控制器、拦截器、配置类、加解密组件与各 Agent 模块中**严禁散落任何硬编码字符串或魔法数字**。
- 包括但不限于：系统配置 Key 与默认值、环境变量键名、HTTP 路由路径、HTTP Header 与网关区域名、请求/响应通用字段名、卡密前缀与字符集、任务单号前缀、日期时间格式与时区默认值、加密算法参数与口令长度阈值、Agent 步骤编码、面向用户的提示文案与业务异常消息，一律必须定义并引用对应职责域的 `*Constants` 常量类。
- 仅允许保留与 JPA 注解字面量强绑定的表/列名（如 `@Table` / `@Column`，若支持编译期常量表达式亦优先引用常量）或 SLF4J 日志格式化占位符结构本身。

### 2. 工具型不可实例化结构
- 所有常量类必须声明为 `public final class XxxConstants`；
- 必须提供私有构造器 `private XxxConstants() {}` 防止实例化或继承；
- 所有常量字段统一使用 `public static final`，命名采用全大写下划线风格 `UPPER_SNAKE_CASE`；
- `*Constants` 中严禁声明静态可变集合/缓存，严禁编写带业务副作用的方法（仅允许 `List.of(...)` / `Set.of(...)` 极简不可变常量集合）；
- 严禁创建 `Constants`、`CommonConstants`、`SettingKeys` 等笼统或旧式命名，所有常量统一收敛至 `com.stanautocard.constant.*Constants` 体系。

### 3. 常量类与枚举的边界
- **有限集合的领域状态/类型**（需要编译期类型安全、`switch` 穷举或附带中文 `label`，如卡密状态、代充任务状态、套餐状态、Agent 驱动模式、凭据字段类型、网关区域）→ 统一定义为 `enum`，归口于 `com.stanautocard.model.enums` 包；
- **所有字面量字符串与默认数值阈值**（配置键、路由路径、HTTP Header、单号前缀、加解密参数、提示文案模板、数量上限）→ 统一定义为 `*Constants`，归口于 `com.stanautocard.constant` 包。

### 4. 按类型划分的 `*Constants` 职责矩阵

| 常量类名 | 所属模块 | 完整包路径 | 职责边界说明 |
|----------|----------|------------|--------------|
| `AgentSpiConstants` | `agent-common` | `com.stanautocard.constant` | Agent 抽象层通用超时阈值、HTTP 远程调用 JSON 字段名、回调签名头与协议常量 |
| `AgentStepConstants` | `agent-common` | `com.stanautocard.constant` | 标准代充流水线阶段编码、阶段中文标题与进度百分比阈值常量 |
| `GeminiAgentConstants` | `gemini-agent` | `com.stanautocard.constant` | Gemini Agent 唯一编码、名称、凭据字段键名、Token 校验规则与默认说明常量 |
| `GptAgentConstants` | `gpt-agent` | `com.stanautocard.constant` | GPT Agent 唯一编码、名称、Session/Token 字段键名、校验规则与默认说明常量 |
| `ApiRouteConstants` | `auto-card-server` | `com.stanautocard.constant` | 前台公共路由、管理后台路由、异步回调路由、健康检查路由及路径变量名常量 |
| `ConfigKeyConstants` | `auto-card-server` | `com.stanautocard.constant` | 数据库系统配置键名、环境变量键名及门户初始化默认配置值常量 |
| `HttpHeaderConstants` | `auto-card-server` | `com.stanautocard.constant` | HTTP Header 名称、Bearer 前缀、网关区域头 `X-Stan-Gateway-Zone` 及响应状态码常量 |
| `SecurityConstants` | `auto-card-server` | `com.stanautocard.constant` | AES-256-GCM 算法参数、JWT/HMAC 签名参数、管理员密码最小长度（12 位）、禁用弱口令集合 |
| `CardTaskConstants` | `auto-card-server` | `com.stanautocard.constant` | 卡密编码字符集、分段长度、生成上限、批量查卡上限（100）、批次号/任务号前缀、线程池参数 |
| `DateTimeConstants` | `auto-card-server` | `com.stanautocard.constant` | 标准日期时间格式、紧凑单号时间格式与默认时区 `Asia/Shanghai` 常量 |
| `PortalSeedConstants` | `auto-card-server` | `com.stanautocard.constant` | 首次启动自动播种的默认套餐档位、权益列表、默认取号说明与导航文案常量 |
| `MessageConstants` | `auto-card-server` | `com.stanautocard.constant` | 全量面向用户的提示消息、参数校验错误文案与业务异常消息模板常量 |

---

## 五、UI/UX Pro Max Minimalist 交付准则

前端开发与视觉迭代须遵循 `.agent/skills/ui-ux-pro-max/SKILL.md` 与 `design-system/stanautocard/MASTER.md`：
1. 保持极简高留白布局，不使用 Emoji 替代功能图标，统一采用干净的 24x24 线性 SVG 图标；
2. 亮色高对比度优先（正文 `#09090B`、次级 `#52525B`、背景 `#FFFFFF` / `#FAFAFA`、1px `#E4E4E7` 边框），杜绝廉价高饱和紫粉渐变；
3. 卡密、批次号、任务号与 Token 凭据统一采用等宽字体渲染，确保可读性与防误读。
