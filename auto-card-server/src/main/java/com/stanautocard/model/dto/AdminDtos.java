package com.stanautocard.model.dto;

import com.stanautocard.agent.common.model.CredentialFieldSpec;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.CardKeyStatus;
import com.stanautocard.model.enums.PlanStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 管理后台鉴权、仪表盘、套餐、卡密库存、任务审计与 Agent 配置相关 DTO 集合。
 */
public final class AdminDtos {

    private AdminDtos() {
    }

    /**
     * 管理员登录请求体。
     */
    public record LoginRequest(
            @NotBlank(message = "请输入管理员账号")
            String username,
            @NotBlank(message = "请输入管理员密码")
            String password
    ) {
    }

    /**
     * 管理员登录成功响应体。
     */
    public record LoginResponse(
            String token,
            String username,
            boolean mustChangePassword,
            long expiresInSeconds
    ) {
    }

    /**
     * 当前管理员会话状态响应体。
     */
    public record AdminProfileResponse(
            String username,
            boolean mustChangePassword
    ) {
    }

    /**
     * 修改管理员登录密码请求体。
     */
    public record ChangePasswordRequest(
            @NotBlank(message = "请输入当前旧密码")
            String oldPassword,
            @NotBlank(message = "请输入不少于 12 位的新密码")
            String newPassword
    ) {
    }

    /**
     * 仪表盘核心运营指标响应体。
     */
    public record DashboardSummaryResponse(
            long totalCards,
            long unusedCards,
            long rechargingCards,
            long usedCards,
            long failedCards,
            long disabledCards,
            long todayUsedCards,
            long totalTasks,
            long processingTasks,
            long successTasks,
            long failedTasks,
            long todaySuccessTasks,
            List<AgentStatusBrief> agents
    ) {
    }

    /**
     * 仪表盘展示的各已注册 Agent 运行摘要。
     */
    public record AgentStatusBrief(
            String agentCode,
            String agentName,
            boolean enabled,
            String driverMode,
            String driverModeLabel,
            boolean healthy,
            String healthDetail
    ) {
    }

    /**
     * 新建或编辑套餐档位请求体。
     */
    public record SavePlanRequest(
            @NotBlank(message = "请选择所属代充 Agent 模块")
            String agentCode,
            @NotBlank(message = "请输入套餐名称")
            String planName,
            @NotBlank(message = "请输入套餐档位编码")
            String tierCode,
            @NotBlank(message = "请输入价格展示文案")
            String priceText,
            String badgeText,
            String description,
            List<String> features,
            String buyUrl,
            @NotNull(message = "请选择套餐状态")
            PlanStatus status,
            Integer sortOrder
    ) {
    }

    /**
     * 管理后台套餐完整视图。
     */
    public record AdminPlanView(
            Long id,
            String agentCode,
            String agentName,
            String planName,
            String tierCode,
            String priceText,
            String badgeText,
            String description,
            List<String> features,
            String buyUrl,
            PlanStatus status,
            String statusLabel,
            Integer sortOrder,
            long cardCount,
            String createdAt,
            String updatedAt
    ) {
    }

    /**
     * 批量生成充值卡密请求体。
     */
    public record GenerateCardsRequest(
            @NotNull(message = "请选择关联的套餐档位")
            Long planId,
            @Min(value = 1, message = "单次至少生成 1 张卡密")
            @Max(value = 500, message = "单次最多生成 500 张卡密")
            int count,
            String customPrefix,
            String remark
    ) {
    }

    /**
     * 批量手工导入卡密请求体。
     */
    public record ImportCardsRequest(
            @NotNull(message = "请选择关联的套餐档位")
            Long planId,
            @NotBlank(message = "请粘贴待导入的卡密列表")
            String rawCodesText,
            String remark
    ) {
    }

    /**
     * 批量生成或导入卡密结果响应体。
     */
    public record BatchCardsResultResponse(
            String batchNo,
            int createdCount,
            int skippedDuplicateCount,
            List<String> generatedCodes
    ) {
    }

    /**
     * 单张卡密状态变更请求体。
     */
    public record UpdateCardStatusRequest(
            @NotNull(message = "请指定目标卡密状态")
            CardKeyStatus status
    ) {
    }

    /**
     * 管理后台卡密列表项视图。
     */
    public record AdminCardView(
            Long id,
            String cardCode,
            String batchNo,
            Long planId,
            String planName,
            String agentCode,
            String agentName,
            CardKeyStatus status,
            String statusLabel,
            String lastTaskNo,
            String remark,
            String usedAt,
            String createdAt,
            String updatedAt
    ) {
    }

    /**
     * 管理后台代充任务审计列表项视图。
     */
    public record AdminTaskView(
            Long id,
            String taskNo,
            String cardCode,
            String agentCode,
            String agentName,
            String planName,
            String tierCode,
            String driverMode,
            String driverModeLabel,
            String maskedCredential,
            String status,
            String statusLabel,
            int progressPercent,
            String currentStepTitle,
            String upstreamOrderId,
            String resultMessage,
            String createdAt,
            String finishedAt,
            List<PortalDtos.TaskStepView> steps
    ) {
    }

    /**
     * 管理后台 Agent 模块与加密通道配置详情视图（敏感密钥仅返回是否已配置布尔位与掩码）。
     */
    public record AdminAgentConfigView(
            String agentCode,
            String agentName,
            String brandBadge,
            String subtitle,
            boolean enabled,
            AgentDriverMode driverMode,
            String driverModeLabel,
            String upstreamApiUrl,
            boolean apiKeyConfigured,
            String apiKeyMask,
            boolean callbackSecretConfigured,
            String callbackSecretMask,
            String tokenGuideUrl,
            String howToRecharge,
            String howToGetToken,
            String estimatedDuration,
            Integer timeoutSeconds,
            Long sandboxStepDelayMs,
            Integer sortOrder,
            boolean healthy,
            String healthDetail,
            List<CredentialFieldSpec> credentialFields,
            String updatedAt
    ) {
    }

    /**
     * 更新指定 Agent 通道配置请求体（apiKey / callbackSecret 留空则保持原加密值不变，clear* 为 true 则清空）。
     */
    public record UpdateAgentConfigRequest(
            boolean enabled,
            @NotNull(message = "请选择驱动模式")
            AgentDriverMode driverMode,
            String upstreamApiUrl,
            String newApiKey,
            boolean clearApiKey,
            String newCallbackSecret,
            boolean clearCallbackSecret,
            String tokenGuideUrl,
            String howToRecharge,
            String howToGetToken,
            String estimatedDuration,
            Integer timeoutSeconds,
            Long sandboxStepDelayMs,
            Integer sortOrder
    ) {
    }

    /**
     * 门户站点全局设置读写 DTO。
     */
    public record PortalSettingsDto(
            @NotBlank(message = "品牌名称不能为空")
            String brandName,
            @NotBlank(message = "首屏主标题不能为空")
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
            List<PortalDtos.NavLinkItem> navLinks
    ) {
    }
}
