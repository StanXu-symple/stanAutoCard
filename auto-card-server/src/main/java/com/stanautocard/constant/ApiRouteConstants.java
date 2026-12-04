package com.stanautocard.constant;

/**
 * 全站 HTTP 接口路由路径与路径变量常量类。
 * 严格区分公共门户接口（/api/public）、管理后台接口（/api/admin）与回调接口（/api/callback）。
 */
public final class ApiRouteConstants {

    private ApiRouteConstants() {
    }

    // ==================== 顶层区域路由前缀与通配模式 ====================

    /**
     * 健康探针接口路径。
     */
    public static final String HEALTH = "/api/health";

    /**
     * 公共门户与自助代充接口基础路径。
     */
    public static final String PUBLIC_BASE = "/api/public";

    /**
     * 管理后台接口基础路径。
     */
    public static final String ADMIN_BASE = "/api/admin";

    /**
     * 上游异步回调接口基础路径。
     */
    public static final String CALLBACK_BASE = "/api/callback";

    /**
     * 管理后台拦截器匹配通配路径。
     */
    public static final String ADMIN_INTERCEPT_PATTERN = "/api/admin/**";

    /**
     * 上游回调拦截器匹配通配路径。
     */
    public static final String CALLBACK_INTERCEPT_PATTERN = "/api/callback/**";

    /**
     * 全量 API 拦截器匹配通配路径。
     */
    public static final String ALL_API_PATTERN = "/api/**";

    // ==================== 公共门户与三步代充子路由 ====================

    /**
     * 获取门户首页聚合配置、已启用 Agent 列表与上架套餐。
     */
    public static final String PUBLIC_PORTAL_OVERVIEW = "/portal";

    /**
     * 获取指定代充业务工作台元数据与动态凭据表单定义。
     */
    public static final String PUBLIC_AGENT_WORKBENCH = "/agents/{agentCode}";

    /**
     * 按自定义路由路径（routePath）解析代充业务工作台元数据。
     */
    public static final String PUBLIC_AGENT_RESOLVE = "/agents-resolve";

    /**
     * 步骤 1：验证卡密有效性并返回所属业务与套餐信息。
     */
    public static final String PUBLIC_VERIFY_CARD = "/recharge/verify-card";

    /**
     * 步骤 2：预检用户填写的目标账号凭据合法性。
     */
    public static final String PUBLIC_VALIDATE_CREDENTIAL = "/recharge/validate-credential";

    /**
     * 步骤 3：提交卡密核销并启动异步代充任务。
     */
    public static final String PUBLIC_SUBMIT_RECHARGE = "/recharge/submit";

    /**
     * 实时轮询查询指定任务单的执行阶段与进度详情。
     */
    public static final String PUBLIC_TASK_DETAIL = "/recharge/tasks/{taskNo}";

    /**
     * 批量查询卡密状态（最多 100 个）。
     */
    public static final String PUBLIC_BATCH_QUERY_CARDS = "/cards/batch-query";

    // ==================== 管理后台鉴权与管理子路由 ====================

    /**
     * 管理员登录获取访问令牌。
     */
    public static final String ADMIN_AUTH_LOGIN = "/auth/login";

    /**
     * 获取当前登录管理员资料及强制改密状态。
     */
    public static final String ADMIN_AUTH_ME = "/auth/me";

    /**
     * 管理员修改登录密码（含首次登录强制改密）。
     */
    public static final String ADMIN_AUTH_CHANGE_PASSWORD = "/auth/change-password";

    /**
     * 管理后台登录完整路径（免令牌校验白名单）。
     */
    public static final String ADMIN_AUTH_LOGIN_FULL = ADMIN_BASE + ADMIN_AUTH_LOGIN;

    /**
     * 管理后台修改密码完整路径（首次改密阶段允许持令牌访问）。
     */
    public static final String ADMIN_AUTH_CHANGE_PASSWORD_FULL = ADMIN_BASE + ADMIN_AUTH_CHANGE_PASSWORD;

    /**
     * 管理后台获取当前管理员信息完整路径。
     */
    public static final String ADMIN_AUTH_ME_FULL = ADMIN_BASE + ADMIN_AUTH_ME;

    /**
     * 仪表盘核心指标概览。
     */
    public static final String ADMIN_DASHBOARD_SUMMARY = "/dashboard/summary";

    /**
     * 套餐档位列表与新建路由。
     */
    public static final String ADMIN_PLANS = "/plans";

    /**
     * 单个套餐档位编辑与删除路由。
     */
    public static final String ADMIN_PLAN_BY_ID = "/plans/{id}";

    /**
     * 卡密分页筛选列表路由。
     */
    public static final String ADMIN_CARDS = "/cards";

    /**
     * 批量自动生成高强度充值卡密路由。
     */
    public static final String ADMIN_CARDS_GENERATE = "/cards/generate";

    /**
     * 批量手工导入外部充值卡密路由。
     */
    public static final String ADMIN_CARDS_IMPORT = "/cards/import";

    /**
     * 导出满足筛选条件的卡密明文列表路由。
     */
    public static final String ADMIN_CARDS_EXPORT = "/cards/export";

    /**
     * 单张卡密状态变更（冻结/解冻/失败重置）路由。
     */
    public static final String ADMIN_CARD_STATUS = "/cards/{id}/status";

    /**
     * 删除未核销卡密路由。
     */
    public static final String ADMIN_CARD_BY_ID = "/cards/{id}";

    /**
     * 代充任务单分页审计列表路由。
     */
    public static final String ADMIN_TASKS = "/tasks";

    /**
     * 管理员人工触发失败任务重置或重试路由。
     */
    public static final String ADMIN_TASK_RESET = "/tasks/{id}/reset-card";

    /**
     * 已注册 Agent 模块与通道配置列表路由。
     */
    public static final String ADMIN_AGENTS = "/agents";

    /**
     * 更新指定 Agent 模块启停、驱动模式与加密上游通道配置路由。
     */
    public static final String ADMIN_AGENT_CONFIG = "/agents/{agentCode}/config";

    /**
     * 快速切换指定代充类型的门户开启/关闭状态路由。
     */
    public static final String ADMIN_AGENT_TOGGLE = "/agents/{agentCode}/toggle";

    /**
     * 删除动态新增的自定义代充类型路由。
     */
    public static final String ADMIN_AGENT_BY_CODE = "/agents/{agentCode}";

    /**
     * 主动执行指定 Agent 模块健康检查路由。
     */
    public static final String ADMIN_AGENT_HEALTH = "/agents/{agentCode}/health";

    /**
     * 读取与保存门户全局站点配置路由。
     */
    public static final String ADMIN_SETTINGS = "/settings";

    // ==================== 上游异步回调子路由 ====================

    /**
     * 接收指定 Agent 上游通道异步充值结果回调通知。
     */
    public static final String CALLBACK_AGENT_NOTIFY = "/agent/{agentCode}";

    // ==================== 通用路径变量与查询参数名称 ====================

    /**
     * 路径变量名：主键 ID。
     */
    public static final String PATH_VAR_ID = "id";

    /**
     * 路径变量名：Agent 模块编码。
     */
    public static final String PATH_VAR_AGENT_CODE = "agentCode";

    /**
     * 路径变量名：代充任务单号。
     */
    public static final String PATH_VAR_TASK_NO = "taskNo";
}
