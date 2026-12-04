package com.stanautocard.agent.common.util;

import com.stanautocard.constant.AgentSpiConstants;

/**
 * 代充凭据脱敏摘要工具类。
 * 确保任何授权 Token、Session JSON 在持久化审计时仅保留首尾少量核对字符。
 */
public final class CredentialMaskUtils {

    private CredentialMaskUtils() {
    }

    /**
     * 对单段敏感字符串执行首尾保留脱敏处理。
     *
     * @param raw 原始凭据字符串
     * @return 脱敏后的掩码文本
     */
    public static String maskSecretValue(String raw) {
        if (raw == null || raw.isBlank()) {
            return AgentSpiConstants.EMPTY_CREDENTIAL_MASK;
        }
        String trimmed = raw.trim();
        int minRevealThreshold = AgentSpiConstants.CREDENTIAL_MASK_PREFIX_LEN
                + AgentSpiConstants.CREDENTIAL_MASK_SUFFIX_LEN;
        if (trimmed.length() <= minRevealThreshold) {
            return AgentSpiConstants.CREDENTIAL_MASK_SYMBOL;
        }
        String prefix = trimmed.substring(0, AgentSpiConstants.CREDENTIAL_MASK_PREFIX_LEN);
        String suffix = trimmed.substring(trimmed.length() - AgentSpiConstants.CREDENTIAL_MASK_SUFFIX_LEN);
        return prefix + AgentSpiConstants.CREDENTIAL_MASK_SYMBOL + suffix;
    }
}
