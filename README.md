# StanAutoCard — 极简主义卡密自动核销与模块化 AI 代充门户系统

**StanAutoCard** 是一套面向 AI 会员订阅代充场景（如 **Google Gemini Pro / Ultra**、**OpenAI ChatGPT Plus / Pro** 等）打造的**多业务门户网站与三步自助卡密核销代充系统**。

系统交互体验参考 `https://gmn.gptai.cc/`，前端基于 **Vue 3 + TypeScript** 并接入 **UI/UX Pro Max（Minimalist 瑞士极简风格）** 构建；后端基于 **JDK 17 + Spring Boot 3 + SQLite（WAL 模式）** 采用 Maven 多模块职责分离架构，支持零侵入横向接入更多代充产品线，并原生支持 **Docker + GitHub Actions + `kejilion.sh` 单容器双端口一键安装与无损更新**。

---

## 一、核心特性

### 1. 极简主义多产品线门户与三步自助工作台
- **极简门户落地页（`/`）：** 提供品牌首屏、「立即充值」双入口引导模态框、四栏快捷服务导航（使用教程 / 卡密购买 / 卡密查询 / 在线客服）、多业务套餐筛选卡片及页脚官方权益声明，可无缝衔接您的发卡商城或 Telegram 发卡机器人（如 `telegramStoreBot`）。
- **动态三步自助代充工作台（`/recharge/:agentCode`）：**
  1. **步骤 1 · 验证充值码：** 核验卡密有效性、归属产品线与绑定套餐档位（验证不消耗卡密；执行中卡密自动恢复实时进度视图）。
  2. **步骤 2 · 绑定授权凭据：** 根据后端对应 `*-agent` 模块声明的 `CredentialFieldSpec` 动态渲染表单（如 Gemini 取号 Token、GPT Session JSON），支持一键打开取号指引页与提交前预检。
  3. **步骤 3 · 自动代充与防吞卡保护：** 实时轮询展示多阶段执行轨迹与上游回执单号；若因凭据异常或上游超时失败，**自动保留卡密额度并回退为可重试状态，绝不吞卡**。
- **百条卡密批量状态查询：** 支持一行一码输入最多 100 张卡密，一键查询激活状态、所属套餐与核销时间。

### 2. 后端 Agent 模块化职责分离架构
```text
stanAutoCard
├── agent-common       # 统一抽象契约层：定义 RechargeAgent SPI 接口、动态凭据模型与 RechargeAgentManager 注册管理中心
├── gemini-agent       # 独立业务模块：实现 Gemini Pro/Ultra 代充流程（内置 SANDBOX 沙箱模拟驱动 + HTTP_REMOTE 远程上游驱动）
├── gpt-agent          # 独立扩展样板模块：实现 ChatGPT Plus/Pro 代充流程，演示后期如何零侵入接入新代充页面
├── auto-card-server   # Spring Boot 3 主服务：SQLite WAL 持久化、AES-256-GCM 敏感配置加密、双端口安全拦截与后台管理
└── frontend           # Vue 3 + Pinia + Vue Router 前端工程（接入 .agent/skills/ui-ux-pro-max 技能，Minimalist 极简风格）
```
> **如何新增或管理代充业务类型（如开启/关闭 Gemini/GPT 代充，或动态新增 Claude/Cursor 代充）？**
> 1. **零代码后台动态新增：** 直接在管理后台「代充类型与路由」点击 **「+ 新增代充类型」**，填写编码（如 `claude`）、显示名称（如 `Claude 代充`）及跳转路由（如 `/recharge/claude` 或外部地址），系统即自动依托 `GenericConfigurableRechargeAgent` 挂载门户入口、套餐归属与三步卡密核销工作台，并支持随时一键开启或关闭任意代充入口。
> 2. **Java 模块深度定制扩展：** 若需编写特定协议定制逻辑，也可新建 Maven 子模块依赖 `agent-common` 实现 `RechargeAgent` 接口并引入 `auto-card-server`。

### 3. 单容器双前端包 + 双端口双向物理隔离
- **公共门户与代充端口（容器内 `8080` / 默认宿主机 `18083`）：** 仅挂载 `dist/portal` 独立前端包，仅能访问门户首页（`/`）、自助代充工作台（`/recharge/*`）与 `/api/public/**`；物理屏蔽一切管理后台路径与接口。
- **管理后台与回调端口（容器内 `8081` / 默认宿主机 `18084`）：** 仅挂载 `dist/admin` 独立前端包，**根路径 `/` 与 `/login` 直接进入管理控制台**（无需手动加 `/admin`），且物理剔除并阻断门户与卡密代充页面（`/recharge/*`、`/api/public/**`），配合后端 `GatewayZoneInterceptor` 实现前后台双向彻底隔离。
- **加密与口令红线：** 上游 API 密钥与回调验签密钥均经 `SECRET_ENCRYPTION_KEY` 进行 **AES-256-GCM** 认证加密后落库；首次使用初始密码登录后台时强制要求修改为不少于 12 位的高强度新密码。

---

## 二、一键部署与更新（`kejilion.sh` 集成）

本项目已完成 `kejilion.sh` 应用市场配置入驻（`apps/stanAutoCard.conf`），支持交互式数据卷挂载校验、随机强口令与加密主密钥初始化、CN GHCR 镜像加速自动回退及菜单 `9. 关联多域名访问`：

```bash
# 方式一：通过应用子命令进入管理选单（输入 1 安装，输入 2 无损更新，输入 3 卸载）
bash kejilion.sh app stanAutoCard

# 方式二：通过顶层快捷别名直接进入
bash kejilion.sh stanAutoCard
```

- **选择 `1. 安装`：** 引导选择公共门户端口（默认 `18083`）、管理与回调端口（默认 `18084`）、宿主机持久化数据卷目录（默认 `/home/docker/stanAutoCard/data`）及初始管理员凭据，自动生成 32 字节 `SECRET_ENCRYPTION_KEY` 并拉起容器。
- **选择 `2. 更新`：** 自动拉取最新镜像并滚动重建容器，**原样保留既有双端口、已绑定域名、SQLite WAL 数据库、管理员密码与 `SECRET_ENCRYPTION_KEY`**，全程无需重复输入。
- **选择 `9. 关联多域名访问`：** 分别为「公共门户与自助代充（如 `gmn.yourdomain.com`）」和「管理后台与异步回调（如 `admin-gmn.yourdomain.com`）」绑定独立 HTTPS 域名。

---

## 三、Docker Compose 独立部署

```bash
git clone https://github.com/StanXu-symple/stanAutoCard.git
cd stanAutoCard
cp .env.example .env
# 编辑 .env 修改 ADMIN_PASSWORD 与 SECRET_ENCRYPTION_KEY
docker compose up -d
```

启动完成后：
- **公共门户首页：** `http://127.0.0.1:18083/`
- **Gemini 代充工作台：** `http://127.0.0.1:18083/recharge/gemini`
- **GPT 代充工作台：** `http://127.0.0.1:18083/recharge/gpt`
- **独立管理后台控制台：** `http://127.0.0.1:18084/`（登录页 `/login`）

---

## 四、本地开发指南

### 环境要求
- **JDK 17+**、**Maven 3.9+**
- **Node.js 20/22+**、**npm 10+**

### 启动后端
```bash
# 运行多模块单元测试与集成测试
mvn test

# 启动 Spring Boot 主服务（默认监听 127.0.0.1:18080，SQLite 自动创建于 ./data/sqlite/）
mvn -pl auto-card-server spring-boot:run
```

### 启动前端
```bash
cd frontend
npm install
npm run dev
```
浏览器访问 `http://localhost:5173`（开发环境下 `/api` 自动代理至 `http://127.0.0.1:18080`）。

---

## 五、远程 HTTP 上游通道协议说明

在管理后台「Agent 通道配置」中将驱动模式从 `SANDBOX` 切换为 `HTTP_REMOTE` 并填写上游地址后，系统将向该地址发送如下标准 `POST` JSON 请求：

```json
{
  "taskNo": "TSK20261204213000AB23CD",
  "agentCode": "gemini",
  "tierCode": "gemini_pro_monthly",
  "planName": "Gemini Pro 官方正版月度代充",
  "credentials": {
    "googleAuthToken": "...",
    "accountEmail": "user@gmail.com"
  }
}
```
- **同步返回终态：** 返回 `{"success": true, "status": "SUCCESS", "upstreamOrderId": "UP-1001", "message": "开通成功"}` 即刻完成核销；返回 `{"success": false, "status": "FAILED", "message": "Token 已过期"}` 自动回退卡密为可重试状态。
- **异步回调完结：** 若上游同步返回 `{"status": "PROCESSING", "upstreamOrderId": "UP-1001", "message": "排队开通中"}`，后续可通过管理端口回调 `POST /api/callback/agent/{agentCode}`（携带请求头 `X-Agent-Callback-Secret`）推送最终结果。

---

## 六、工程规范与设计系统说明

- **全局架构与编码规范：** 详见 [AGENTS.md](./AGENTS.md)（严格执行全中文注释规范与 `com.stanautocard.constant.*Constants` 职责矩阵常量化设计原则）。
- **UI/UX Pro Max 设计技能与令牌：** 已集成于 `.agent/skills/ui-ux-pro-max/`，项目极简主义设计主规范详见 [design-system/stanautocard/MASTER.md](./design-system/stanautocard/MASTER.md)。
