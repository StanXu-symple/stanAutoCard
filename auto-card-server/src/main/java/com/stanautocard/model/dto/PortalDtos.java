package com.stanautocard.model.dto;

import com.stanautocard.agent.common.model.CredentialFieldSpec;
import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.Map;

/**
 * 前台公共门户与三步自助代充工作台相关请求与响应 DTO 集合。
 */
public final class PortalDtos {

    private PortalDtos() {
    }

    /**
     * 顶部导航自定义外链条目。
     */
    public record NavLinkItem(
            String label,
            String url,
            boolean external
    ) {
    }

    /**
     * 门户展示的已启用代充业务摘要（含动态路由跳转地址 routePath）。
     */
    public record PublicAgentSummary(
            String agentCode,
            String agentName,
            String routePath,
            String brandBadge,
            String subtitle,
            String estimatedDuration,
            List<String> highlightBadges
    ) {
    }

    /**
     * 门户与工作台公开展示的代充套餐卡片视图（含所属代充类型的跳转路由）。
     */
    public record PublicPlanView(
            Long id,
            String agentCode,
            String agentName,
            String agentRoutePath,
            String planName,
            String tierCode,
            String priceText,
            String badgeText,
            String description,
            List<String> features,
            String buyUrl
    ) {
    }

    /**
     * 门户首页完整聚合响应。
     */
    public record PortalOverviewResponse(
            String brandName,
            String heroTitle,
            String heroSubtitle,
            String primaryAgentCode,
            String buyCardUrl,
            String tutorialUrl,
            String supportUrl,
            String featureIntroUrl,
            String footerCopyright,
            String disclaimerText,
            String noticeBanner,
            List<NavLinkItem> navLinks,
            List<PublicAgentSummary> agents,
            List<PublicPlanView> plans
    ) {
    }

    /**
     * 代充工作台详情响应。
     */
    public record AgentWorkbenchResponse(
            String agentCode,
            String agentName,
            String routePath,
            String brandBadge,
            String subtitle,
            String estimatedDuration,
            String tokenGuideUrl,
            String howToRecharge,
            String howToGetToken,
            String buyCardUrl,
            String supportUrl,
            List<String> highlightBadges,
            List<CredentialFieldSpec> credentialFields,
            List<PublicPlanView> plans,
            List<PublicAgentSummary> availableAgents
    ) {
    }

    /**
     * 步骤 1：验证卡密请求体。
     */
    public record VerifyCardRequest(
            @NotBlank(message = "请输入您的充值卡密")
            String cardCode,
            String expectedAgentCode
    ) {
    }

    /**
     * 步骤 1：验证卡密成功响应体。
     */
    public record VerifyCardResponse(
            String cardCode,
            String status,
            String statusLabel,
            boolean redeemable,
            String activeTaskNo,
            String agentCode,
            String agentName,
            String agentRoutePath,
            Long planId,
            String planName,
            String tierCode,
            String priceText
    ) {
    }

    /**
     * 步骤 2：预检目标账号凭据请求体。
     */
    public record ValidateCredentialRequest(
            @NotBlank(message = "缺少代充模块编码")
            String agentCode,
            Map<String, String> credentials
    ) {
    }

    /**
     * 步骤 2：预检凭据响应体。
     */
    public record ValidateCredentialResponse(
            boolean valid,
            String maskedCredential
    ) {
    }

    /**
     * 步骤 3：提交核销并启动代充请求体。
     */
    public record SubmitRechargeRequest(
            @NotBlank(message = "请输入您的充值卡密")
            String cardCode,
            String agentCode,
            Map<String, String> credentials
    ) {
    }

    /**
     * 代充阶段时间线节点视图。
     */
    public record TaskStepView(
            String stepCode,
            String stepTitle,
            String status,
            String statusLabel,
            int progressPercent,
            String detailMessage,
            String updatedAt
    ) {
    }

    /**
     * 代充任务实时详情与轮询响应体。
     */
    public record TaskProgressResponse(
            String taskNo,
            String cardCode,
            String agentCode,
            String agentName,
            String planName,
            String tierCode,
            String maskedCredential,
            String status,
            String statusLabel,
            int progressPercent,
            String currentStepTitle,
            String upstreamOrderId,
            String resultMessage,
            boolean cardSafeToRetry,
            String createdAt,
            String finishedAt,
            List<TaskStepView> steps
    ) {
    }

    /**
     * 批量查询卡密状态请求体。
     */
    public record BatchQueryCardsRequest(
            List<String> cardCodes
    ) {
    }

    /**
     * 批量查询单条卡密状态视图（含对应代充类型路由地址以便一键跳转充值）。
     */
    public record CardPublicStatusItem(
            String cardCode,
            boolean exists,
            String status,
            String statusLabel,
            boolean redeemable,
            String agentCode,
            String agentName,
            String agentRoutePath,
            String planName,
            String lastTaskNo,
            String usedAt
    ) {
    }
}
