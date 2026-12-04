package com.stanautocard.constant;

import java.util.List;

/**
 * OpenAI GPT 代充扩展模块（gpt-agent）专属常量类。
 * 收敛 GPT Plus / Pro 代充业务标识、Session JSON 凭据字段键名、校验规则与默认说明文案。
 */
public final class GptAgentConstants {

    private GptAgentConstants() {
    }

    /**
     * GPT Agent 唯一模块编码（同时用于路由参数 `/recharge/gpt`）。
     */
    public static final String AGENT_CODE = "gpt";

    /**
     * GPT Agent 中文服务名称。
     */
    public static final String AGENT_NAME = "GPT 代充";

    /**
     * GPT 品牌英文角标。
     */
    public static final String BRAND_BADGE = "OPENAI · CHATGPT";

    /**
     * GPT 工作台副标题。
     */
    public static final String SUBTITLE = "正规账单通道 · 提交 Session 凭据全自动开通 ChatGPT Plus / Pro 会员";

    /**
     * 默认排序权重。
     */
    public static final int DEFAULT_SORT_ORDER = 20;

    /**
     * 预计开通耗时说明。
     */
    public static final String ESTIMATED_DURATION_TEXT = "通常 1-3 分钟即可完成开通，最长不超过 8 分钟";

    /**
     * 默认获取 ChatGPT Session JSON 官方接口地址。
     */
    public static final String DEFAULT_SESSION_GUIDE_URL = "https://chatgpt.com/api/auth/session";

    /**
     * 默认如何充值说明文案。
     */
    public static final String DEFAULT_HOW_TO_RECHARGE = "无需提供 OpenAI 账号密码，在浏览器登录 chatgpt.com 后访问取 Session 链接，将整段 JSON 或 accessToken 粘贴至下方即可自动开通。";

    /**
     * 默认如何获取凭据说明文案。
     */
    public static final String DEFAULT_HOW_TO_GET_SESSION = "先在浏览器保持 ChatGPT 登录状态，新标签页打开 https://chatgpt.com/api/auth/session ，全选（Ctrl+A / Cmd+A）复制整段内容粘贴到下方输入框。";

    /**
     * 支持的典型档位角标展示列表（不可变常量集合）。
     */
    public static final List<String> HIGHLIGHT_BADGES = List.of(
            "ChatGPT Plus $20 月度",
            "ChatGPT Pro $200 专业版",
            "零封号正规订阅通道"
    );

    // ==================== GPT 动态凭据表单字段定义 ====================

    /**
     * 主凭据字段键名：ChatGPT Session JSON 或 AccessToken。
     */
    public static final String FIELD_SESSION_TOKEN = "chatgptSessionPayload";

    /**
     * 主凭据字段标签。
     */
    public static final String LABEL_SESSION_TOKEN = "ChatGPT Session JSON / AccessToken";

    /**
     * 主凭据字段输入占位提示。
     */
    public static final String PLACEHOLDER_SESSION_TOKEN = "请粘贴 https://chatgpt.com/api/auth/session 返回的整段 JSON 或 eyJ 开头的 accessToken";

    /**
     * 主凭据字段底部辅助说明。
     */
    public static final String HELPER_SESSION_TOKEN = "系统会自动提取其中的 accessToken 与账号标识用于校验当前订阅状态并发起充值。";

    /**
     * 次级可选字段键名：OpenAI 账号邮箱备注。
     */
    public static final String FIELD_OPENAI_EMAIL = "openaiEmail";

    /**
     * 次级字段标签。
     */
    public static final String LABEL_OPENAI_EMAIL = "OpenAI 账号邮箱（选填核对）";

    /**
     * 次级字段输入占位提示。
     */
    public static final String PLACEHOLDER_OPENAI_EMAIL = "例如 user@domain.com，选填核对项";

    /**
     * 次级字段底部辅助说明。
     */
    public static final String HELPER_OPENAI_EMAIL = "若粘贴的是完整 Session JSON，系统也可自动识别邮箱信息。";

    // ==================== 校验阈值与阶段提示文案 ====================

    /**
     * Session 凭据最小有效字符长度。
     */
    public static final int MIN_SESSION_LENGTH = 20;

    /**
     * Session 凭据最大允许字符长度。
     */
    public static final int MAX_SESSION_LENGTH = 32768;

    /**
     * Session JSON 中常见的 accessToken 字段关键字。
     */
    public static final String JSON_KEY_ACCESS_TOKEN = "accessToken";

    /**
     * JWT 标准前缀特征。
     */
    public static final String JWT_HEADER_PREFIX = "eyJ";

    /**
     * 缺少 GPT Session 凭据错误文案。
     */
    public static final String ERR_SESSION_REQUIRED = "请粘贴 ChatGPT Session JSON 或有效的 accessToken";

    /**
     * GPT Session 长度或结构不合法错误文案。
     */
    public static final String ERR_SESSION_INVALID = "ChatGPT Session 凭据格式无效（请粘贴包含 accessToken 的完整 JSON 或有效令牌）";

    /**
     * 沙箱阶段明细日志：资格检测通过。
     */
    public static final String LOG_ELIGIBILITY_PASSED = "ChatGPT Session 令牌解析成功，当前账号无冲突活跃订阅，允许发起代充";

    /**
     * 沙箱阶段明细日志：提交结算通道。
     */
    public static final String LOG_SUBMITTED_CHANNEL = "已向 OpenAI 正版订阅通道提交 [%s] 账单结算请求";

    /**
     * 沙箱阶段明细日志：开通成功回执。
     */
    public static final String LOG_SUCCESS_FINAL = "ChatGPT 会员订阅已生效，请重新打开 chatgpt.com 体验完整模型权益";
}
