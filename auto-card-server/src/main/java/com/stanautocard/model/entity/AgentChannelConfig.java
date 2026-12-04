package com.stanautocard.model.entity;

import com.stanautocard.model.enums.AgentDriverMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 代充 Agent 模块运行时通道配置持久化实体。
 * 上游密钥与回调密钥均以 AES-256-GCM 密文落库存储。
 */
@Entity
@Table(name = "agent_channel_configs")
public class AgentChannelConfig {

    @Id
    @Column(name = "agent_code", nullable = false)
    private String agentCode;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Enumerated(EnumType.STRING)
    @Column(name = "driver_mode", nullable = false)
    private AgentDriverMode driverMode;

    @Column(name = "upstream_api_url")
    private String upstreamApiUrl;

    @Column(name = "encrypted_api_key")
    private String encryptedApiKey;

    @Column(name = "encrypted_callback_secret")
    private String encryptedCallbackSecret;

    @Column(name = "token_guide_url")
    private String tokenGuideUrl;

    @Column(name = "how_to_recharge")
    private String howToRecharge;

    @Column(name = "how_to_get_token")
    private String howToGetToken;

    @Column(name = "estimated_duration")
    private String estimatedDuration;

    @Column(name = "timeout_seconds", nullable = false)
    private Integer timeoutSeconds;

    @Column(name = "sandbox_step_delay_ms", nullable = false)
    private Long sandboxStepDelayMs;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Column(name = "updated_at", nullable = false)
    private String updatedAt;

    public String getAgentCode() {
        return agentCode;
    }

    public void setAgentCode(String agentCode) {
        this.agentCode = agentCode;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public AgentDriverMode getDriverMode() {
        return driverMode;
    }

    public void setDriverMode(AgentDriverMode driverMode) {
        this.driverMode = driverMode;
    }

    public String getUpstreamApiUrl() {
        return upstreamApiUrl;
    }

    public void setUpstreamApiUrl(String upstreamApiUrl) {
        this.upstreamApiUrl = upstreamApiUrl;
    }

    public String getEncryptedApiKey() {
        return encryptedApiKey;
    }

    public void setEncryptedApiKey(String encryptedApiKey) {
        this.encryptedApiKey = encryptedApiKey;
    }

    public String getEncryptedCallbackSecret() {
        return encryptedCallbackSecret;
    }

    public void setEncryptedCallbackSecret(String encryptedCallbackSecret) {
        this.encryptedCallbackSecret = encryptedCallbackSecret;
    }

    public String getTokenGuideUrl() {
        return tokenGuideUrl;
    }

    public void setTokenGuideUrl(String tokenGuideUrl) {
        this.tokenGuideUrl = tokenGuideUrl;
    }

    public String getHowToRecharge() {
        return howToRecharge;
    }

    public void setHowToRecharge(String howToRecharge) {
        this.howToRecharge = howToRecharge;
    }

    public String getHowToGetToken() {
        return howToGetToken;
    }

    public void setHowToGetToken(String howToGetToken) {
        this.howToGetToken = howToGetToken;
    }

    public String getEstimatedDuration() {
        return estimatedDuration;
    }

    public void setEstimatedDuration(String estimatedDuration) {
        this.estimatedDuration = estimatedDuration;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Long getSandboxStepDelayMs() {
        return sandboxStepDelayMs;
    }

    public void setSandboxStepDelayMs(Long sandboxStepDelayMs) {
        this.sandboxStepDelayMs = sandboxStepDelayMs;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
