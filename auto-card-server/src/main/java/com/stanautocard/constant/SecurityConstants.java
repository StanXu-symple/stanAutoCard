package com.stanautocard.constant;

import java.util.Set;

/**
 * 安全加解密、密码强度策略与管理端令牌常量类。
 */
public final class SecurityConstants {

    private SecurityConstants() {
    }

    /**
     * 对称密钥算法名称。
     */
    public static final String KEY_ALGORITHM_AES = "AES";

    /**
     * AES-GCM 认证加密转换模式。
     */
    public static final String CIPHER_AES_GCM = "AES/GCM/NoPadding";

    /**
     * SHA-256 摘要算法名称（用于将任意长度主密钥规范派生为 256 位 AES 密钥）。
     */
    public static final String DIGEST_SHA256 = "SHA-256";

    /**
     * 管理端令牌签名算法名称。
     */
    public static final String HMAC_SHA256 = "HmacSHA256";

    /**
     * GCM 随机初始化向量（IV）字节长度。
     */
    public static final int GCM_IV_LENGTH_BYTES = 12;

    /**
     * GCM 认证标签位数。
     */
    public static final int GCM_TAG_LENGTH_BITS = 128;

    /**
     * BCrypt 密码哈希工作因子强度。
     */
    public static final int BCRYPT_STRENGTH = 10;

    /**
     * 管理员新密码强制最小长度（12 位）。
     */
    public static final int MIN_ADMIN_PASSWORD_LENGTH = 12;

    /**
     * 管理员新密码最大允许长度。
     */
    public static final int MAX_ADMIN_PASSWORD_LENGTH = 128;

    /**
     * 管理员会话令牌默认有效时长（12 小时，单位秒）。
     */
    public static final long TOKEN_TTL_SECONDS = 43200L;

    /**
     * 自签紧凑令牌分段连接符。
     */
    public static final String TOKEN_PART_DELIMITER = ".";

    /**
     * 自签紧凑令牌分段转义正则。
     */
    public static final String TOKEN_PART_SPLIT_REGEX = "\\.";

    /**
     * 令牌载荷内部字段分隔符。
     */
    public static final String TOKEN_PAYLOAD_SEP = "|";

    /**
     * 令牌载荷内部字段拆分正则。
     */
    public static final String TOKEN_PAYLOAD_SPLIT_REGEX = "\\|";

    /**
     * 严禁使用的公开弱口令黑名单（不可变常量集合，比较前统一转小写）。
     */
    public static final Set<String> FORBIDDEN_WEAK_PASSWORDS = Set.of(
            "admin",
            "admin123",
            "admin123456",
            "admin12345678",
            "password",
            "password1234",
            "123456789012",
            "change_me_123",
            "stanautocard"
    );

    /**
     * 敏感字段在接口响应中的掩码占位提示。
     */
    public static final String SECRET_CONFIGURED_MASK = "********（已加密存储）";
}
