package com.stanautocard.constant;

import java.util.List;

/**
 * 系统首次启动初始化种子常量类。
 * 用于在空库首次启动时播种默认门户配置与 Gemini / GPT 官方代充示例套餐档位。
 */
public final class PortalSeedConstants {

    private PortalSeedConstants() {
    }

    /**
     * 默认品牌名称。
     */
    public static final String DEFAULT_BRAND_NAME = "StanAutoCard";

    /**
     * 默认门户首屏主标题。
     */
    public static final String DEFAULT_HERO_TITLE = "Gemini Pro / Ultra 与 GPT 会员自助代充门户";

    /**
     * 默认门户首屏副标题。
     */
    public static final String DEFAULT_HERO_SUBTITLE = "购买充值卡密后，免账号密码提交授权凭据，全自动完成官方正版订阅开通。";

    /**
     * 默认外链购卡商城占位地址（管理员可在后台替换为自己的发卡商城或 Telegram 机器人链接）。
     */
    public static final String DEFAULT_BUY_CARD_URL = "#plans";

    /**
     * 默认使用教程文档占位链接。
     */
    public static final String DEFAULT_TUTORIAL_URL = "/recharge/gemini";

    /**
     * 默认在线客服占位链接。
     */
    public static final String DEFAULT_SUPPORT_URL = "https://t.me/";

    /**
     * 默认官方权益说明外链。
     */
    public static final String DEFAULT_FEATURE_INTRO_URL = "https://one.google.com/about/google-ai-plans/";

    /**
     * 默认页脚版权声明。
     */
    public static final String DEFAULT_FOOTER_COPYRIGHT = "© 2026 StanAutoCard · 官方正规渠道自助代充门户";

    /**
     * 默认免责声明文案。
     */
    public static final String DEFAULT_DISCLAIMER = "各套餐支持的模型与额度以账号所在地区及官方最新订阅权益说明为准。";

    /**
     * 默认顶部公告（默认留空不弹出）。
     */
    public static final String DEFAULT_EMPTY_NOTICE = "";

    /**
     * 默认顶部扩展导航链接 JSON 字符串。
     */
    public static final String DEFAULT_NAV_LINKS_JSON = "[{\"label\":\"官方权益说明\",\"url\":\"https://one.google.com/about/google-ai-plans/\",\"external\":true}]";

    // ==================== 默认种子套餐 1：Gemini Pro ====================

    /**
     * 种子套餐 1 名称。
     */
    public static final String PLAN_GEMINI_PRO_NAME = "Gemini Pro 官方正版月度代充";

    /**
     * 种子套餐 1 上游档位编码。
     */
    public static final String PLAN_GEMINI_PRO_TIER = "gemini_pro_monthly";

    /**
     * 种子套餐 1 展示价格文案。
     */
    public static final String PLAN_GEMINI_PRO_PRICE = "¥129 / 月";

    /**
     * 种子套餐 1 副标题描述。
     */
    public static final String PLAN_GEMINI_PRO_DESC = "解锁 Google 最新旗舰多模态推理模型与 2TB 云端存储空间";

    /**
     * 种子套餐 1 推荐标签。
     */
    public static final String PLAN_BADGE_POPULAR = "主推方案";

    /**
     * 种子套餐 1 权益列表。
     */
    public static final List<String> PLAN_GEMINI_PRO_FEATURES = List.of(
            "支持最新 Gemini Pro / Thinking 高阶推理模型",
            "支持图像生成与长上下文文档代码深度解析",
            "免交账号密码，取号 Token 官方渠道直充",
            "包含 Google One 2TB 共享云端存储权益"
    );

    // ==================== 默认种子套餐 2：Gemini Ultra ====================

    /**
     * 种子套餐 2 名称。
     */
    public static final String PLAN_GEMINI_ULTRA_NAME = "Gemini Ultra 尊享高配代充";

    /**
     * 种子套餐 2 上游档位编码。
     */
    public static final String PLAN_GEMINI_ULTRA_TIER = "gemini_ultra_monthly";

    /**
     * 种子套餐 2 展示价格文案。
     */
    public static final String PLAN_GEMINI_ULTRA_PRICE = "¥1399 / 月";

    /**
     * 种子套餐 2 副标题描述。
     */
    public static final String PLAN_GEMINI_ULTRA_DESC = "面向重度科研与创作团队的 20x 超高配额旗舰订阅";

    /**
     * 种子套餐 2 推荐标签。
     */
    public static final String PLAN_BADGE_FLAGSHIP = "尊享旗舰";

    /**
     * 种子套餐 2 权益列表。
     */
    public static final List<String> PLAN_GEMINI_ULTRA_FEATURES = List.of(
            "20 倍超高模型调用速率与深度研究配额",
            "解锁旗舰视频生成与实时多模态交互优先体验",
            "30TB 超大容量云端存储与专属订阅通道",
            "全程自动化核销回执，异常自动保护卡密"
    );

    // ==================== 默认种子套餐 3：ChatGPT Plus ====================

    /**
     * 种子套餐 3 名称。
     */
    public static final String PLAN_GPT_PLUS_NAME = "ChatGPT Plus 官方正版月度代充";

    /**
     * 种子套餐 3 上游档位编码。
     */
    public static final String PLAN_GPT_PLUS_TIER = "gpt_plus_monthly";

    /**
     * 种子套餐 3 展示价格文案。
     */
    public static final String PLAN_GPT_PLUS_PRICE = "¥145 / 月";

    /**
     * 种子套餐 3 副标题描述。
     */
    public static final String PLAN_GPT_PLUS_DESC = "粘贴 Session JSON 全自动完成 OpenAI 官方 Plus 订阅开通";

    /**
     * 种子套餐 3 推荐标签。
     */
    public static final String PLAN_BADGE_STANDARD = "热门代充";

    /**
     * 种子套餐 3 权益列表。
     */
    public static final List<String> PLAN_GPT_PLUS_FEATURES = List.of(
            "畅享 OpenAI 最新旗舰对话、推理与编程模型",
            "支持高级语音模式、联网检索与文件数据分析",
            "Session 令牌直充，零账号密码泄露风险",
            "1-3 分钟极速到账，实时可查执行流水"
    );
}
