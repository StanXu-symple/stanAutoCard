package com.stanautocard.constant;

/**
 * Agent 抽象接口层协议、超时与远程调用字段常量类。
 * 统一规范所有代充子模块与远程上游通道交互时的 JSON 键名、HTTP 头及默认阈值。
 */
public final class AgentSpiConstants {

    private AgentSpiConstants() {
    }

    // ==================== 默认超时与沙箱节奏阈值 ====================

    /**
     * 远程上游 HTTP 连接默认超时秒数。
     */
    public static final int DEFAULT_CONNECT_TIMEOUT_SECONDS = 10;

    /**
     * 远程上游 HTTP 请求默认读取超时秒数。
     */
    public static final int DEFAULT_REQUEST_TIMEOUT_SECONDS = 60;

    /**
     * 沙箱模拟驱动每阶段默认停顿毫秒数，用于真实还原前端进度轮询体验。
     */
    public static final long DEFAULT_SANDBOX_STEP_DELAY_MS = 350L;

    /**
     * 凭据摘要脱敏展示保留前缀字符数。
     */
    public static final int CREDENTIAL_MASK_PREFIX_LEN = 6;

    /**
     * 凭据摘要脱敏展示保留后缀字符数。
     */
    public static final int CREDENTIAL_MASK_SUFFIX_LEN = 4;

    /**
     * 凭据掩码中间替代占位符。
     */
    public static final String CREDENTIAL_MASK_SYMBOL = "****";

    /**
     * 空凭据掩码展示文本。
     */
    public static final String EMPTY_CREDENTIAL_MASK = "未提供凭据";

    // ==================== 沙箱特殊触发指令标识 ====================

    /**
     * 沙箱模式下在凭据中包含该标记可主动模拟上游充值失败，用于防吞卡自动化回归测试。
     */
    public static final String SANDBOX_FORCE_FAIL_MARKER = "MOCK_FAIL";

    // ==================== 远程 HTTP 上游通道标准协议字段 ====================

    /**
     * HTTP Content-Type 请求头名称。
     */
    public static final String HEADER_CONTENT_TYPE = "Content-Type";

    /**
     * JSON 媒体类型声明值。
     */
    public static final String CONTENT_TYPE_JSON = "application/json;charset=UTF-8";

    /**
     * 远程上游鉴权请求头名称。
     */
    public static final String HEADER_AUTHORIZATION = "Authorization";

    /**
     * Bearer 令牌前缀。
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * 回调签名请求头名称（供上游回调管理端口时验签使用）。
     */
    public static final String HEADER_CALLBACK_SECRET = "X-Agent-Callback-Secret";

    /**
     * 远程请求/响应字段：本系统任务单号。
     */
    public static final String FIELD_TASK_NO = "taskNo";

    /**
     * 远程请求字段：Agent 业务模块编码。
     */
    public static final String FIELD_AGENT_CODE = "agentCode";

    /**
     * 远程请求字段：上游套餐档位编码。
     */
    public static final String FIELD_TIER_CODE = "tierCode";

    /**
     * 远程请求字段：套餐中文名称。
     */
    public static final String FIELD_PLAN_NAME = "planName";

    /**
     * 远程请求字段：用户提交的凭据键值集合。
     */
    public static final String FIELD_CREDENTIALS = "credentials";

    /**
     * 远程响应/回调字段：是否成功布尔标记。
     */
    public static final String FIELD_SUCCESS = "success";

    /**
     * 远程响应/回调字段：状态字符串（如 SUCCESS / PROCESSING / FAILED）。
     */
    public static final String FIELD_STATUS = "status";

    /**
     * 远程响应/回调字段：上游回执流水单号。
     */
    public static final String FIELD_UPSTREAM_ORDER_ID = "upstreamOrderId";

    /**
     * 远程响应/回调字段：结果说明或错误原因。
     */
    public static final String FIELD_MESSAGE = "message";

    /**
     * 远程状态值：处理中（等待异步回调完成）。
     */
    public static final String REMOTE_STATUS_PROCESSING = "PROCESSING";

    /**
     * 远程状态值：充值成功。
     */
    public static final String REMOTE_STATUS_SUCCESS = "SUCCESS";

    /**
     * 远程状态值：充值失败。
     */
    public static final String REMOTE_STATUS_FAILED = "FAILED";

    /**
     * HTTP 成功状态码下界（含）。
     */
    public static final int HTTP_OK_MIN = 200;

    /**
     * HTTP 成功状态码上界（不含）。
     */
    public static final int HTTP_OK_MAX_EXCLUSIVE = 300;

    /**
     * 沙箱回执单号前缀连接符。
     */
    public static final String SANDBOX_RECEIPT_PREFIX = "SBX-";

    // ==================== Agent 抽象层统一异常与状态文案 ====================

    /**
     * 未找到指定编码的代充 Agent 模块错误模板。
     */
    public static final String MSG_AGENT_NOT_REGISTERED = "未注册编码为 [%s] 的代充服务模块";

    /**
     * 远程驱动缺少上游接口地址配置错误文案。
     */
    public static final String MSG_MISSING_UPSTREAM_URL = "当前代充模块已启用远程 HTTP 驱动，但尚未在后台配置上游接口地址";

    /**
     * 远程驱动调用失败错误模板。
     */
    public static final String MSG_REMOTE_HTTP_ERROR = "调用上游代充接口失败（HTTP %d）：%s";

    /**
     * 远程驱动网络通讯异常模板。
     */
    public static final String MSG_REMOTE_NETWORK_ERROR = "连接上游代充接口发生网络异常：%s";

    /**
     * 沙箱主动触发失败演示文案。
     */
    public static final String MSG_SANDBOX_FORCED_FAILURE = "沙箱演示：检测到模拟失败指令，已中断开通并保留卡密可用性";

    /**
     * 健康检查正常说明文案（沙箱模式）。
     */
    public static final String MSG_HEALTH_SANDBOX_OK = "沙箱模拟驱动运行就绪";

    /**
     * 健康检查正常说明文案（远程 HTTP 模式）。
     */
    public static final String MSG_HEALTH_REMOTE_OK = "远程 HTTP 上游通道配置完整";

    // ==================== 动态可配置代充类型通用常量 ====================

    /**
     * 动态代充类型默认路由前缀。
     */
    public static final String DEFAULT_RECHARGE_ROUTE_PREFIX = "/recharge/";

    /**
     * 动态代充类型默认主凭据字段键名。
     */
    public static final String DEFAULT_DYNAMIC_TOKEN_KEY = "authToken";

    /**
     * 动态代充类型默认主凭据字段标题。
     */
    public static final String DEFAULT_DYNAMIC_TOKEN_LABEL = "授权凭据 / Token";

    /**
     * 动态代充类型默认主凭据占位提示。
     */
    public static final String DEFAULT_DYNAMIC_TOKEN_PLACEHOLDER = "请粘贴取号页面返回的授权 Token 或账号会话凭据";

    /**
     * 动态代充类型默认主凭据底部安全提示。
     */
    public static final String DEFAULT_DYNAMIC_TOKEN_HELPER = "系统仅将该一次性授权凭据用于会员订阅开通核验，全程脱敏审计。";

    /**
     * 动态代充类型默认选填账号核对字段键名。
     */
    public static final String DEFAULT_DYNAMIC_ACCOUNT_KEY = "accountHint";

    /**
     * 动态代充类型默认选填账号核对字段标题。
     */
    public static final String DEFAULT_DYNAMIC_ACCOUNT_LABEL = "目标账号标识 / 邮箱（选填核对）";

    /**
     * 动态代充类型默认选填账号占位提示。
     */
    public static final String DEFAULT_DYNAMIC_ACCOUNT_PLACEHOLDER = "选填，仅用于回执单核对归属账号";

    /**
     * 动态凭据最小长度阈值。
     */
    public static final int MIN_DYNAMIC_CREDENTIAL_LENGTH = 6;

    /**
     * 动态凭据最大长度阈值。
     */
    public static final int MAX_DYNAMIC_CREDENTIAL_LENGTH = 32768;

    /**
     * 动态必填字段缺失提示模板。
     */
    public static final String ERR_DYNAMIC_FIELD_REQUIRED = "请填写必填项：%s";

    /**
     * 动态主凭据长度过短提示模板。
     */
    public static final String ERR_DYNAMIC_FIELD_TOO_SHORT = "[%s] 内容长度过短（至少 %d 个字符），请检查是否复制完整";

    /**
     * 动态代充沙箱阶段日志：凭据预检通过模板。
     */
    public static final String LOG_DYNAMIC_ELIGIBILITY_OK = "[%s] 授权凭据校验通过，目标账号满足开通条件";

    /**
     * 动态代充沙箱阶段日志：提交开通请求模板。
     */
    public static final String LOG_DYNAMIC_SUBMIT_CHANNEL = "已向 [%s] 订阅通道提交套餐 [%s] 开通请求";

    /**
     * 动态代充沙箱阶段日志：开通完成模板。
     */
    public static final String LOG_DYNAMIC_SUCCESS_FINAL = "[%s] 会员权益已成功激活到账，请前往对应官方平台刷新查看";
}
