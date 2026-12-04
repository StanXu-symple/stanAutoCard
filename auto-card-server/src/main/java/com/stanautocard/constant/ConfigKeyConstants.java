package com.stanautocard.constant;

/**
 * 系统配置键名、环境变量键名及全局默认配置值常量类。
 */
public final class ConfigKeyConstants {

    private ConfigKeyConstants() {
    }

    // ==================== 容器与运行时环境变量键名 ====================

    /**
     * Spring 配置属性：初始管理员账号。
     */
    public static final String PROP_ADMIN_USERNAME = "${stan.security.admin-username:admin}";

    /**
     * Spring 配置属性：初始管理员密码（生产环境由 kejilion .env 注入高强度随机口令）。
     */
    public static final String PROP_ADMIN_PASSWORD = "${stan.security.admin-password:StanAutoCard_Dev_2026!}";

    /**
     * Spring 配置属性：主加密密钥（用于加密存储上游 API 密钥及签名管理员令牌）。
     */
    public static final String PROP_SECRET_KEY = "${stan.security.secret-encryption-key:U3RhbkF1dG9DYXJkRGV2U2VjcmV0S2V5MzJCeXRlc1hZWlo=}";

    /**
     * Spring 配置属性：是否严格强制校验双端口网关区域头（生产容器内开启，本地单端口调试可按需放宽）。
     */
    public static final String PROP_ENFORCE_GATEWAY_ZONE = "${stan.security.enforce-gateway-zone:false}";

    /**
     * 默认管理员用户名。
     */
    public static final String DEFAULT_ADMIN_USERNAME = "admin";

    // ==================== 数据库门户配置表（system_settings）键名 ====================

    /**
     * 门户配置键：品牌名称。
     */
    public static final String SITE_BRAND_NAME = "site.brand_name";

    /**
     * 门户配置键：首屏主标题。
     */
    public static final String SITE_HERO_TITLE = "site.hero_title";

    /**
     * 门户配置键：首屏副标题说明。
     */
    public static final String SITE_HERO_SUBTITLE = "site.hero_subtitle";

    /**
     * 门户配置键：默认主推代充模块编码。
     */
    public static final String SITE_PRIMARY_AGENT = "site.primary_agent";

    /**
     * 门户配置键：购卡商城总入口外链（如对接 telegramStoreBot 商城地址）。
     */
    public static final String SITE_BUY_CARD_URL = "site.buy_card_url";

    /**
     * 门户配置键：使用教程外链地址。
     */
    public static final String SITE_TUTORIAL_URL = "site.tutorial_url";

    /**
     * 门户配置键：在线客服链接地址。
     */
    public static final String SITE_SUPPORT_URL = "site.support_url";

    /**
     * 门户配置键：特色产品或权益说明外链地址。
     */
    public static final String SITE_FEATURE_INTRO_URL = "site.feature_intro_url";

    /**
     * 门户配置键：顶部导航扩展外链 JSON 数组。
     */
    public static final String SITE_NAV_LINKS_JSON = "site.nav_links_json";

    /**
     * 门户配置键：页脚版权文案。
     */
    public static final String SITE_FOOTER_COPYRIGHT = "site.footer_copyright";

    /**
     * 门户配置键：权益说明底部免责声明文案。
     */
    public static final String SITE_DISCLAIMER_TEXT = "site.disclaimer_text";

    /**
     * 门户配置键：站点顶部横幅公告文案（为空则不展示）。
     */
    public static final String SITE_NOTICE_BANNER = "site.notice_banner";
}
