-- ============================================================================
-- StanAutoCard SQLite 数据库初始化脚本（幂等建表，遵循全中文注释规范）
-- ============================================================================

-- 1. 管理员账户表：保存登录凭据哈希、首次登录强制改密标记与令牌版本号
CREATE TABLE IF NOT EXISTS admin_accounts (
    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    username             TEXT    NOT NULL UNIQUE,
    password_hash        TEXT    NOT NULL,
    must_change_password INTEGER NOT NULL DEFAULT 1,
    token_version        INTEGER NOT NULL DEFAULT 1,
    created_at           TEXT    NOT NULL,
    updated_at           TEXT    NOT NULL
);

-- 2. 系统门户全局配置表：以键值结构保存站点品牌、首屏文案、外链地址与公告
CREATE TABLE IF NOT EXISTS system_settings (
    setting_key   TEXT PRIMARY KEY,
    setting_value TEXT NOT NULL,
    updated_at    TEXT NOT NULL
);

-- 3. 代充类型与 Agent 通道配置表：统一承载内置模块（gemini/gpt）与后台动态新增的任意代充类型及路由配置
CREATE TABLE IF NOT EXISTS agent_channel_configs (
    agent_code                TEXT PRIMARY KEY,
    agent_name                TEXT,
    brand_badge               TEXT,
    subtitle                  TEXT,
    route_path                TEXT,
    builtin_flag              INTEGER NOT NULL DEFAULT 0,
    enabled                   INTEGER NOT NULL DEFAULT 1,
    driver_mode               TEXT    NOT NULL DEFAULT 'SANDBOX',
    upstream_api_url          TEXT,
    encrypted_api_key         TEXT,
    encrypted_callback_secret TEXT,
    token_guide_url           TEXT,
    how_to_recharge           TEXT,
    how_to_get_token          TEXT,
    estimated_duration        TEXT,
    highlight_badges_json     TEXT    NOT NULL DEFAULT '[]',
    credential_fields_json    TEXT,
    timeout_seconds           INTEGER NOT NULL DEFAULT 60,
    sandbox_step_delay_ms     INTEGER NOT NULL DEFAULT 350,
    sort_order                INTEGER NOT NULL DEFAULT 10,
    updated_at                TEXT    NOT NULL
);

-- 4. 代充套餐档位表：绑定对应的代充类型编码、价格文案、权益列表与外链购卡地址
CREATE TABLE IF NOT EXISTS recharge_plans (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    agent_code    TEXT    NOT NULL,
    plan_name     TEXT    NOT NULL,
    tier_code     TEXT    NOT NULL,
    price_text    TEXT    NOT NULL,
    badge_text    TEXT,
    description   TEXT,
    features_json TEXT    NOT NULL DEFAULT '[]',
    buy_url       TEXT,
    status        TEXT    NOT NULL DEFAULT 'ACTIVE',
    sort_order    INTEGER NOT NULL DEFAULT 10,
    created_at    TEXT    NOT NULL,
    updated_at    TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_recharge_plans_agent_status ON recharge_plans (agent_code, status, sort_order);

-- 5. 卡密库存表：管理充值卡密状态流转、乐观锁版本号及最近关联代充任务单号
CREATE TABLE IF NOT EXISTS card_keys (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    card_code    TEXT    NOT NULL UNIQUE,
    batch_no     TEXT    NOT NULL,
    plan_id      INTEGER NOT NULL,
    agent_code   TEXT    NOT NULL,
    status       TEXT    NOT NULL DEFAULT 'UNUSED',
    last_task_no TEXT,
    remark       TEXT,
    used_at      TEXT,
    version      INTEGER NOT NULL DEFAULT 0,
    created_at   TEXT    NOT NULL,
    updated_at   TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_card_keys_status_agent ON card_keys (status, agent_code);
CREATE INDEX IF NOT EXISTS idx_card_keys_batch_no ON card_keys (batch_no);
CREATE INDEX IF NOT EXISTS idx_card_keys_plan_id ON card_keys (plan_id);

-- 6. 代充执行任务审计表：记录每次核销请求的状态、阶段轨迹 JSON、脱敏凭据与上游回执单号
CREATE TABLE IF NOT EXISTS recharge_tasks (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    task_no            TEXT    NOT NULL UNIQUE,
    card_id            INTEGER NOT NULL,
    card_code          TEXT    NOT NULL,
    plan_id            INTEGER NOT NULL,
    plan_name          TEXT    NOT NULL,
    tier_code          TEXT    NOT NULL,
    agent_code         TEXT    NOT NULL,
    driver_mode        TEXT    NOT NULL,
    masked_credential  TEXT    NOT NULL,
    status             TEXT    NOT NULL DEFAULT 'PENDING',
    progress_percent   INTEGER NOT NULL DEFAULT 0,
    current_step_title TEXT,
    steps_json         TEXT    NOT NULL DEFAULT '[]',
    upstream_order_id  TEXT,
    result_message     TEXT,
    finished_at        TEXT,
    created_at         TEXT    NOT NULL,
    updated_at         TEXT    NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_recharge_tasks_status_agent ON recharge_tasks (status, agent_code);
CREATE INDEX IF NOT EXISTS idx_recharge_tasks_card_code ON recharge_tasks (card_code);
