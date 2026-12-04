package com.stanautocard.constant;

import java.util.List;

/**
 * Google Gemini 代充模块（gemini-agent）专属常量类。
 * 收敛 Gemini 业务标识、动态凭据表单字段键名、校验规则与默认说明文案。
 */
public final class GeminiAgentConstants {

    private GeminiAgentConstants() {
    }

    /**
     * Gemini Agent 唯一模块编码（同时用于路由参数 `/recharge/gemini`）。
     */
    public static final String AGENT_CODE = "gemini";

    /**
     * Gemini Agent 中文服务名称。
     */
    public static final String AGENT_NAME = "Gemini 代充";

    /**
     * Gemini 品牌英文角标。
     */
    public static final String BRAND_BADGE = "GOOGLE · GEMINI";

    /**
     * Gemini 工作台副标题。
     */
    public static final String SUBTITLE = "官方正版渠道 · 免上号 Token 自助开通 Gemini Pro / Ultra 会员";

    /**
     * 默认排序权重（数值越小越靠前，作为门户主推第一产品线）。
     */
    public static final int DEFAULT_SORT_ORDER = 10;

    /**
     * 预计开通耗时说明。
     */
    public static final String ESTIMATED_DURATION_TEXT = "通常 2-5 分钟自动完成，高峰期最长不超过 10 分钟";

    /**
     * 默认取号服务指引占位链接（可在管理后台动态修改）。
     */
    public static final String DEFAULT_TOKEN_GUIDE_URL = "https://accounts.google.com/";

    /**
     * 默认如何充值说明文案。
     */
    public static final String DEFAULT_HOW_TO_RECHARGE = "无需提供 Google 账号密码，打开取号页面登录 Google 账号后复制返回的整段授权 Token 粘贴至下方即可自动充值。";

    /**
     * 默认如何获取凭据说明文案。
     */
    public static final String DEFAULT_HOW_TO_GET_TOKEN = "点击取号入口链接完成 Google 登录，将页面返回的整段 Token 字符串完整复制粘贴到凭据框；若提示地区受限请联系在线客服。";

    /**
     * 支持的典型档位角标展示列表（不可变常量集合）。
     */
    public static final List<String> HIGHLIGHT_BADGES = List.of(
            "Gemini Pro 月度/年度",
            "Gemini Ultra 20x 额度",
            "免密安全自助核销"
    );

    // ==================== Gemini 动态凭据表单字段定义 ====================

    /**
     * 主凭据字段键名：Google 取号页面返回的授权 Token。
     */
    public static final String FIELD_ACCESS_TOKEN = "googleAuthToken";

    /**
     * 主凭据字段标签。
     */
    public static final String LABEL_ACCESS_TOKEN = "Google 取号授权 Token";

    /**
     * 主凭据字段输入占位提示。
     */
    public static final String PLACEHOLDER_ACCESS_TOKEN = "请完整粘贴取号页面返回的 Google Token 或授权凭据字符串（至少 16 位）";

    /**
     * 主凭据字段底部辅助说明。
     */
    public static final String HELPER_ACCESS_TOKEN = "系统仅将该一次性凭据用于官方订阅通道核验与开通，全程脱敏审计不留存明文密码。";

    /**
     * 次级可选字段键名：目标 Google 邮箱备注（便于核对账号归属）。
     */
    public static final String FIELD_ACCOUNT_EMAIL = "accountEmail";

    /**
     * 次级字段标签。
     */
    public static final String LABEL_ACCOUNT_EMAIL = "Google 账号邮箱（选填核对）";

    /**
     * 次级字段输入占位提示。
     */
    public static final String PLACEHOLDER_ACCOUNT_EMAIL = "例如 example@gmail.com，仅用于回执单核对";

    /**
     * 次级字段底部辅助说明。
     */
    public static final String HELPER_ACCOUNT_EMAIL = "选填项；填写后可在任务回执中核对充值目标邮箱。";

    // ==================== 凭据校验阈值与阶段提示文案 ====================

    /**
     * Gemini 授权 Token 最小有效字符长度。
     */
    public static final int MIN_TOKEN_LENGTH = 16;

    /**
     * Gemini 授权 Token 最大允许字符长度。
     */
    public static final int MAX_TOKEN_LENGTH = 16384;

    /**
     * 邮箱简单格式校验符号。
     */
    public static final String EMAIL_AT_SYMBOL = "@";

    /**
     * 缺少 Gemini Token 校验错误文案。
     */
    public static final String ERR_TOKEN_REQUIRED = "请粘贴取号页面返回的 Google 授权 Token";

    /**
     * Gemini Token 长度不足错误文案。
     */
    public static final String ERR_TOKEN_TOO_SHORT = "Google 授权 Token 长度异常（至少需 16 个字符），请检查是否复制完整";

    /**
     * 选填邮箱格式不合法错误文案。
     */
    public static final String ERR_EMAIL_INVALID = "选填的 Google 账号邮箱格式不正确，请包含有效的 @ 域名后缀或留空";

    /**
     * 沙箱阶段明细日志：资格检测通过。
     */
    public static final String LOG_ELIGIBILITY_PASSED = "Google 授权 Token 结构校验通过，目标账号符合 Google One AI 订阅开通条件";

    /**
     * 沙箱阶段明细日志：提交 Google 订阅通道。
     */
    public static final String LOG_SUBMITTED_CHANNEL = "已向 Google 官方订阅结算通道提交 [%s] 开通指令";

    /**
     * 沙箱阶段明细日志：开通成功回执。
     */
    public static final String LOG_SUCCESS_FINAL = "Gemini 会员权益已成功激活到账，请前往 gemini.google.com 刷新查看最新配额";
}
