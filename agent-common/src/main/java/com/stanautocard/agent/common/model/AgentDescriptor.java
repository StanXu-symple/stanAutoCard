package com.stanautocard.agent.common.model;

import java.util.List;

/**
 * 代充 Agent 模块静态能力描述符。
 * 向门户前端与管理后台暴露模块基础信息、默认文案及动态凭据表单结构。
 *
 * @param agentCode            模块全局唯一编码（用于路由与套餐关联，如 gemini / gpt）
 * @param agentName            模块中文展示名称
 * @param brandBadge           工作台顶部品牌角标文案
 * @param subtitle             工作台副标题文案
 * @param sortOrder            门户导航默认排序权重（越小越靠前）
 * @param estimatedDuration    默认预计充值完成时间提示
 * @param defaultTokenGuideUrl 默认取号或凭据获取指引链接
 * @param defaultHowToRecharge 默认「如何充值」说明文案
 * @param defaultHowToGetToken 默认「如何获取凭据」说明文案
 * @param highlightBadges      工作台展示的核心优势标签列表
 * @param credentialFields     步骤二所需填写的动态凭据字段列表
 */
public record AgentDescriptor(
        String agentCode,
        String agentName,
        String brandBadge,
        String subtitle,
        int sortOrder,
        String estimatedDuration,
        String defaultTokenGuideUrl,
        String defaultHowToRecharge,
        String defaultHowToGetToken,
        List<String> highlightBadges,
        List<CredentialFieldSpec> credentialFields
) {
}
