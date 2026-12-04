package com.stanautocard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.registry.RechargeAgentManager;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.constant.AgentSpiConstants;
import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.ConfigKeyConstants;
import com.stanautocard.constant.GeminiAgentConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.constant.PortalSeedConstants;
import com.stanautocard.constant.SecurityConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.model.entity.AgentChannelConfig;
import com.stanautocard.model.entity.RechargePlan;
import com.stanautocard.model.entity.SystemSetting;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.PlanStatus;
import com.stanautocard.repository.AgentChannelConfigRepository;
import com.stanautocard.repository.CardKeyRepository;
import com.stanautocard.repository.RechargePlanRepository;
import com.stanautocard.repository.SystemSettingRepository;
import com.stanautocard.security.SecretCryptoService;
import com.stanautocard.util.TimeFormatUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 门户站点配置、代充套餐档位与 Agent 通道配置管理服务。
 */
@Service
public class PortalSettingService {

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private static final TypeReference<List<PortalDtos.NavLinkItem>> NAV_LINK_LIST_TYPE = new TypeReference<>() {
    };

    private final SystemSettingRepository settingRepository;
    private final AgentChannelConfigRepository agentConfigRepository;
    private final RechargePlanRepository planRepository;
    private final CardKeyRepository cardKeyRepository;
    private final RechargeAgentManager agentManager;
    private final SecretCryptoService cryptoService;
    private final ObjectMapper objectMapper;

    public PortalSettingService(
            SystemSettingRepository settingRepository,
            AgentChannelConfigRepository agentConfigRepository,
            RechargePlanRepository planRepository,
            CardKeyRepository cardKeyRepository,
            RechargeAgentManager agentManager,
            SecretCryptoService cryptoService,
            ObjectMapper objectMapper
    ) {
        this.settingRepository = settingRepository;
        this.agentConfigRepository = agentConfigRepository;
        this.planRepository = planRepository;
        this.cardKeyRepository = cardKeyRepository;
        this.agentManager = agentManager;
        this.cryptoService = cryptoService;
        this.objectMapper = objectMapper;
    }

    /**
     * 组装前台门户首页聚合视图（仅暴露已启用 Agent 模块与上架套餐）。
     */
    @Transactional(readOnly = true)
    public PortalDtos.PortalOverviewResponse getPublicPortalOverview() {
        Map<String, String> settings = loadSettingsMap();
        List<PortalDtos.PublicAgentSummary> enabledAgents = listEnabledPublicAgents();
        Map<String, String> enabledAgentNames = new LinkedHashMap<>();
        for (PortalDtos.PublicAgentSummary summary : enabledAgents) {
            enabledAgentNames.put(summary.agentCode(), summary.agentName());
        }

        String defaultBuyUrl = settings.getOrDefault(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        List<PortalDtos.PublicPlanView> publicPlans = planRepository.findByStatusOrderBySortOrderAscIdAsc(PlanStatus.ACTIVE)
                .stream()
                .filter(plan -> enabledAgentNames.containsKey(plan.getAgentCode()))
                .map(plan -> toPublicPlanView(plan, enabledAgentNames.get(plan.getAgentCode()), defaultBuyUrl))
                .toList();

        String configuredPrimary = settings.getOrDefault(ConfigKeyConstants.SITE_PRIMARY_AGENT, GeminiAgentConstants.AGENT_CODE);
        if (!enabledAgentNames.containsKey(configuredPrimary) && !enabledAgents.isEmpty()) {
            configuredPrimary = enabledAgents.get(0).agentCode();
        }

        return new PortalDtos.PortalOverviewResponse(
                settings.getOrDefault(ConfigKeyConstants.SITE_BRAND_NAME, PortalSeedConstants.DEFAULT_BRAND_NAME),
                settings.getOrDefault(ConfigKeyConstants.SITE_HERO_TITLE, PortalSeedConstants.DEFAULT_HERO_TITLE),
                settings.getOrDefault(ConfigKeyConstants.SITE_HERO_SUBTITLE, PortalSeedConstants.DEFAULT_HERO_SUBTITLE),
                configuredPrimary,
                defaultBuyUrl,
                settings.getOrDefault(ConfigKeyConstants.SITE_TUTORIAL_URL, PortalSeedConstants.DEFAULT_TUTORIAL_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_SUPPORT_URL, PortalSeedConstants.DEFAULT_SUPPORT_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_FEATURE_INTRO_URL, PortalSeedConstants.DEFAULT_FEATURE_INTRO_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_FOOTER_COPYRIGHT, PortalSeedConstants.DEFAULT_FOOTER_COPYRIGHT),
                settings.getOrDefault(ConfigKeyConstants.SITE_DISCLAIMER_TEXT, PortalSeedConstants.DEFAULT_DISCLAIMER),
                settings.getOrDefault(ConfigKeyConstants.SITE_NOTICE_BANNER, PortalSeedConstants.DEFAULT_EMPTY_NOTICE),
                parseNavLinks(settings.get(ConfigKeyConstants.SITE_NAV_LINKS_JSON)),
                enabledAgents,
                publicPlans
        );
    }

    /**
     * 获取指定代充业务工作台（/recharge/:agentCode）所需的动态表单与引导说明。
     */
    @Transactional(readOnly = true)
    public PortalDtos.AgentWorkbenchResponse getPublicAgentWorkbench(String agentCode) {
        RechargeAgent agent = agentManager.findAgent(agentCode)
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_NOT_FOUND,
                        String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, agentCode)
                ));
        AgentDescriptor desc = agent.descriptor();
        AgentChannelConfig cfg = getOrDefaultAgentConfig(desc);
        if (!cfg.isEnabled()) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_DISABLED, desc.agentName()));
        }

        Map<String, String> settings = loadSettingsMap();
        String defaultBuyUrl = settings.getOrDefault(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        String supportUrl = settings.getOrDefault(ConfigKeyConstants.SITE_SUPPORT_URL, PortalSeedConstants.DEFAULT_SUPPORT_URL);

        List<PortalDtos.PublicPlanView> plans = planRepository
                .findByAgentCodeAndStatusOrderBySortOrderAscIdAsc(desc.agentCode(), PlanStatus.ACTIVE)
                .stream()
                .map(plan -> toPublicPlanView(plan, desc.agentName(), defaultBuyUrl))
                .toList();

        return new PortalDtos.AgentWorkbenchResponse(
                desc.agentCode(),
                desc.agentName(),
                desc.brandBadge(),
                desc.subtitle(),
                nonBlankOr(cfg.getEstimatedDuration(), desc.estimatedDuration()),
                nonBlankOr(cfg.getTokenGuideUrl(), desc.defaultTokenGuideUrl()),
                nonBlankOr(cfg.getHowToRecharge(), desc.defaultHowToRecharge()),
                nonBlankOr(cfg.getHowToGetToken(), desc.defaultHowToGetToken()),
                defaultBuyUrl,
                supportUrl,
                desc.highlightBadges(),
                desc.credentialFields(),
                plans,
                listEnabledPublicAgents()
        );
    }

    /**
     * 构建供 Agent 执行引擎使用的已解密运行时配置快照。
     */
    @Transactional(readOnly = true)
    public AgentRuntimeConfig buildAgentRuntimeConfig(String agentCode) {
        RechargeAgent agent = agentManager.getRequiredAgent(agentCode);
        AgentChannelConfig cfg = getOrDefaultAgentConfig(agent.descriptor());
        String decryptedApiKey = cryptoService.decrypt(cfg.getEncryptedApiKey());
        return new AgentRuntimeConfig(
                cfg.getDriverMode(),
                cfg.getUpstreamApiUrl(),
                decryptedApiKey,
                nonBlankOr(cfg.getTokenGuideUrl(), agent.descriptor().defaultTokenGuideUrl()),
                cfg.getTimeoutSeconds() != null ? cfg.getTimeoutSeconds() : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS,
                cfg.getSandboxStepDelayMs() != null ? cfg.getSandboxStepDelayMs() : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS
        );
    }

    /**
     * 判断指定 Agent 模块当前是否处于启用开放状态。
     */
    @Transactional(readOnly = true)
    public boolean isAgentEnabled(String agentCode) {
        RechargeAgent agent = agentManager.getRequiredAgent(agentCode);
        return getOrDefaultAgentConfig(agent.descriptor()).isEnabled();
    }

    /**
     * 解密获取指定 Agent 模块配置的异步回调验签密钥（未配置则返回 null）。
     */
    @Transactional(readOnly = true)
    public String getDecryptedCallbackSecret(String agentCode) {
        return agentConfigRepository.findById(agentCode)
                .map(cfg -> cryptoService.decrypt(cfg.getEncryptedCallbackSecret()))
                .orElse(null);
    }

    // ==================== 管理后台：门户站点配置管理 ====================

    @Transactional(readOnly = true)
    public AdminDtos.PortalSettingsDto getAdminPortalSettings() {
        Map<String, String> settings = loadSettingsMap();
        return new AdminDtos.PortalSettingsDto(
                settings.getOrDefault(ConfigKeyConstants.SITE_BRAND_NAME, PortalSeedConstants.DEFAULT_BRAND_NAME),
                settings.getOrDefault(ConfigKeyConstants.SITE_HERO_TITLE, PortalSeedConstants.DEFAULT_HERO_TITLE),
                settings.getOrDefault(ConfigKeyConstants.SITE_HERO_SUBTITLE, PortalSeedConstants.DEFAULT_HERO_SUBTITLE),
                settings.getOrDefault(ConfigKeyConstants.SITE_PRIMARY_AGENT, GeminiAgentConstants.AGENT_CODE),
                settings.getOrDefault(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_TUTORIAL_URL, PortalSeedConstants.DEFAULT_TUTORIAL_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_SUPPORT_URL, PortalSeedConstants.DEFAULT_SUPPORT_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_FEATURE_INTRO_URL, PortalSeedConstants.DEFAULT_FEATURE_INTRO_URL),
                settings.getOrDefault(ConfigKeyConstants.SITE_FOOTER_COPYRIGHT, PortalSeedConstants.DEFAULT_FOOTER_COPYRIGHT),
                settings.getOrDefault(ConfigKeyConstants.SITE_DISCLAIMER_TEXT, PortalSeedConstants.DEFAULT_DISCLAIMER),
                settings.getOrDefault(ConfigKeyConstants.SITE_NOTICE_BANNER, PortalSeedConstants.DEFAULT_EMPTY_NOTICE),
                parseNavLinks(settings.get(ConfigKeyConstants.SITE_NAV_LINKS_JSON))
        );
    }

    @Transactional
    public AdminDtos.PortalSettingsDto updateAdminPortalSettings(AdminDtos.PortalSettingsDto req) {
        String now = TimeFormatUtils.nowStandard();
        upsertSetting(ConfigKeyConstants.SITE_BRAND_NAME, req.brandName().trim(), now);
        upsertSetting(ConfigKeyConstants.SITE_HERO_TITLE, req.heroTitle().trim(), now);
        upsertSetting(ConfigKeyConstants.SITE_HERO_SUBTITLE, nullToEmpty(req.heroSubtitle()), now);
        upsertSetting(ConfigKeyConstants.SITE_PRIMARY_AGENT, nonBlankOr(req.primaryAgentCode(), GeminiAgentConstants.AGENT_CODE), now);
        upsertSetting(ConfigKeyConstants.SITE_BUY_CARD_URL, nullToEmpty(req.buyCardUrl()), now);
        upsertSetting(ConfigKeyConstants.SITE_TUTORIAL_URL, nullToEmpty(req.tutorialUrl()), now);
        upsertSetting(ConfigKeyConstants.SITE_SUPPORT_URL, nullToEmpty(req.supportUrl()), now);
        upsertSetting(ConfigKeyConstants.SITE_FEATURE_INTRO_URL, nullToEmpty(req.featureIntroUrl()), now);
        upsertSetting(ConfigKeyConstants.SITE_FOOTER_COPYRIGHT, nullToEmpty(req.footerCopyright()), now);
        upsertSetting(ConfigKeyConstants.SITE_DISCLAIMER_TEXT, nullToEmpty(req.disclaimerText()), now);
        upsertSetting(ConfigKeyConstants.SITE_NOTICE_BANNER, nullToEmpty(req.noticeBanner()), now);
        upsertSetting(ConfigKeyConstants.SITE_NAV_LINKS_JSON, toJsonArray(req.navLinks()), now);
        return getAdminPortalSettings();
    }

    // ==================== 管理后台：Agent 通道与加密密钥管理 ====================

    @Transactional(readOnly = true)
    public List<AdminDtos.AdminAgentConfigView> listAdminAgentConfigs() {
        List<AdminDtos.AdminAgentConfigView> views = new ArrayList<>();
        for (RechargeAgent agent : agentManager.listAllAgents()) {
            views.add(buildAdminAgentView(agent));
        }
        views.sort(Comparator.comparingInt(AdminDtos.AdminAgentConfigView::sortOrder));
        return views;
    }

    @Transactional
    public AdminDtos.AdminAgentConfigView updateAgentConfig(String agentCode, AdminDtos.UpdateAgentConfigRequest req) {
        RechargeAgent agent = agentManager.getRequiredAgent(agentCode);
        AgentDescriptor desc = agent.descriptor();
        AgentChannelConfig cfg = getOrDefaultAgentConfig(desc);

        cfg.setEnabled(req.enabled());
        cfg.setDriverMode(req.driverMode());
        cfg.setUpstreamApiUrl(trimToNull(req.upstreamApiUrl()));

        if (req.clearApiKey()) {
            cfg.setEncryptedApiKey(null);
        } else if (req.newApiKey() != null && !req.newApiKey().isBlank()) {
            cfg.setEncryptedApiKey(cryptoService.encrypt(req.newApiKey().trim()));
        }

        if (req.clearCallbackSecret()) {
            cfg.setEncryptedCallbackSecret(null);
        } else if (req.newCallbackSecret() != null && !req.newCallbackSecret().isBlank()) {
            cfg.setEncryptedCallbackSecret(cryptoService.encrypt(req.newCallbackSecret().trim()));
        }

        cfg.setTokenGuideUrl(nonBlankOr(req.tokenGuideUrl(), desc.defaultTokenGuideUrl()));
        cfg.setHowToRecharge(nonBlankOr(req.howToRecharge(), desc.defaultHowToRecharge()));
        cfg.setHowToGetToken(nonBlankOr(req.howToGetToken(), desc.defaultHowToGetToken()));
        cfg.setEstimatedDuration(nonBlankOr(req.estimatedDuration(), desc.estimatedDuration()));
        cfg.setTimeoutSeconds(req.timeoutSeconds() != null && req.timeoutSeconds() > 0
                ? req.timeoutSeconds()
                : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
        cfg.setSandboxStepDelayMs(req.sandboxStepDelayMs() != null && req.sandboxStepDelayMs() >= 0
                ? req.sandboxStepDelayMs()
                : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
        cfg.setSortOrder(req.sortOrder() != null ? req.sortOrder() : desc.sortOrder());
        cfg.setUpdatedAt(TimeFormatUtils.nowStandard());

        agentConfigRepository.save(cfg);
        return buildAdminAgentView(agent);
    }

    @Transactional(readOnly = true)
    public AgentHealthStatus checkAgentHealth(String agentCode) {
        RechargeAgent agent = agentManager.getRequiredAgent(agentCode);
        return agent.checkHealth(buildAgentRuntimeConfig(agent.descriptor().agentCode()));
    }

    // ==================== 管理后台：代充套餐档位 CRUD ====================

    @Transactional(readOnly = true)
    public List<AdminDtos.AdminPlanView> listAdminPlans() {
        return planRepository.findAllByOrderBySortOrderAscIdAsc()
                .stream()
                .map(this::toAdminPlanView)
                .toList();
    }

    @Transactional
    public AdminDtos.AdminPlanView createPlan(AdminDtos.SavePlanRequest req) {
        RechargeAgent agent = agentManager.getRequiredAgent(req.agentCode());
        String now = TimeFormatUtils.nowStandard();

        RechargePlan plan = new RechargePlan();
        applyPlanFields(plan, agent.descriptor().agentCode(), req);
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);
        return toAdminPlanView(planRepository.save(plan));
    }

    @Transactional
    public AdminDtos.AdminPlanView updatePlan(Long id, AdminDtos.SavePlanRequest req) {
        RechargePlan plan = planRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_PLAN_NOT_FOUND));
        RechargeAgent agent = agentManager.getRequiredAgent(req.agentCode());

        applyPlanFields(plan, agent.descriptor().agentCode(), req);
        plan.setUpdatedAt(TimeFormatUtils.nowStandard());
        return toAdminPlanView(planRepository.save(plan));
    }

    @Transactional
    public void deletePlan(Long id) {
        RechargePlan plan = planRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_PLAN_NOT_FOUND));
        long boundCards = cardKeyRepository.countByPlanId(plan.getId());
        if (boundCards > 0) {
            throw new BusinessException(String.format(MessageConstants.ERR_PLAN_HAS_CARDS, boundCards));
        }
        planRepository.delete(plan);
    }

    /**
     * 获取指定 ID 套餐，不存在则抛出受控异常。
     */
    @Transactional(readOnly = true)
    public RechargePlan getRequiredPlan(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_PLAN_NOT_FOUND));
    }

    /**
     * 解析 Agent 友好名称。
     */
    public String resolveAgentName(String agentCode) {
        return agentManager.findAgent(agentCode)
                .map(a -> a.descriptor().agentName())
                .orElse(agentCode);
    }

    // ==================== 内部转换与辅助方法 ====================

    private void applyPlanFields(RechargePlan plan, String normalizedAgentCode, AdminDtos.SavePlanRequest req) {
        plan.setAgentCode(normalizedAgentCode);
        plan.setPlanName(req.planName().trim());
        plan.setTierCode(req.tierCode().trim());
        plan.setPriceText(req.priceText().trim());
        plan.setBadgeText(trimToNull(req.badgeText()));
        plan.setDescription(trimToNull(req.description()));
        plan.setFeaturesJson(toJsonArray(req.features()));
        plan.setBuyUrl(trimToNull(req.buyUrl()));
        plan.setStatus(req.status());
        plan.setSortOrder(req.sortOrder() != null ? req.sortOrder() : CardTaskConstants.DEFAULT_SORT_ORDER);
    }

    private AdminDtos.AdminPlanView toAdminPlanView(RechargePlan plan) {
        long cardCount = cardKeyRepository.countByPlanId(plan.getId());
        return new AdminDtos.AdminPlanView(
                plan.getId(),
                plan.getAgentCode(),
                resolveAgentName(plan.getAgentCode()),
                plan.getPlanName(),
                plan.getTierCode(),
                plan.getPriceText(),
                plan.getBadgeText(),
                plan.getDescription(),
                parseStringList(plan.getFeaturesJson()),
                plan.getBuyUrl(),
                plan.getStatus(),
                plan.getStatus().getLabel(),
                plan.getSortOrder(),
                cardCount,
                plan.getCreatedAt(),
                plan.getUpdatedAt()
        );
    }

    private PortalDtos.PublicPlanView toPublicPlanView(RechargePlan plan, String agentName, String fallbackBuyUrl) {
        return new PortalDtos.PublicPlanView(
                plan.getId(),
                plan.getAgentCode(),
                agentName,
                plan.getPlanName(),
                plan.getTierCode(),
                plan.getPriceText(),
                plan.getBadgeText(),
                plan.getDescription(),
                parseStringList(plan.getFeaturesJson()),
                nonBlankOr(plan.getBuyUrl(), fallbackBuyUrl)
        );
    }

    private List<PortalDtos.PublicAgentSummary> listEnabledPublicAgents() {
        record SortableAgent(int order, PortalDtos.PublicAgentSummary summary) {
        }
        List<SortableAgent> list = new ArrayList<>();
        for (RechargeAgent agent : agentManager.listAllAgents()) {
            AgentDescriptor desc = agent.descriptor();
            AgentChannelConfig cfg = getOrDefaultAgentConfig(desc);
            if (cfg.isEnabled()) {
                int order = cfg.getSortOrder() != null ? cfg.getSortOrder() : desc.sortOrder();
                list.add(new SortableAgent(
                        order,
                        new PortalDtos.PublicAgentSummary(
                                desc.agentCode(),
                                desc.agentName(),
                                desc.brandBadge(),
                                desc.subtitle(),
                                nonBlankOr(cfg.getEstimatedDuration(), desc.estimatedDuration()),
                                desc.highlightBadges()
                        )
                ));
            }
        }
        return list.stream()
                .sorted(Comparator.comparingInt(SortableAgent::order))
                .map(SortableAgent::summary)
                .toList();
    }

    private AdminDtos.AdminAgentConfigView buildAdminAgentView(RechargeAgent agent) {
        AgentDescriptor desc = agent.descriptor();
        AgentChannelConfig cfg = getOrDefaultAgentConfig(desc);
        AgentHealthStatus health = agent.checkHealth(buildAgentRuntimeConfig(desc.agentCode()));
        boolean hasApiKey = cfg.getEncryptedApiKey() != null && !cfg.getEncryptedApiKey().isBlank();
        boolean hasCallbackSecret = cfg.getEncryptedCallbackSecret() != null && !cfg.getEncryptedCallbackSecret().isBlank();
        return new AdminDtos.AdminAgentConfigView(
                desc.agentCode(),
                desc.agentName(),
                desc.brandBadge(),
                desc.subtitle(),
                cfg.isEnabled(),
                cfg.getDriverMode(),
                cfg.getDriverMode().getLabel(),
                cfg.getUpstreamApiUrl(),
                hasApiKey,
                hasApiKey ? SecurityConstants.SECRET_CONFIGURED_MASK : null,
                hasCallbackSecret,
                hasCallbackSecret ? SecurityConstants.SECRET_CONFIGURED_MASK : null,
                nonBlankOr(cfg.getTokenGuideUrl(), desc.defaultTokenGuideUrl()),
                nonBlankOr(cfg.getHowToRecharge(), desc.defaultHowToRecharge()),
                nonBlankOr(cfg.getHowToGetToken(), desc.defaultHowToGetToken()),
                nonBlankOr(cfg.getEstimatedDuration(), desc.estimatedDuration()),
                cfg.getTimeoutSeconds(),
                cfg.getSandboxStepDelayMs(),
                cfg.getSortOrder(),
                health.healthy(),
                health.detail(),
                desc.credentialFields(),
                cfg.getUpdatedAt()
        );
    }

    private AgentChannelConfig getOrDefaultAgentConfig(AgentDescriptor desc) {
        return agentConfigRepository.findById(desc.agentCode()).orElseGet(() -> {
            AgentChannelConfig fallback = new AgentChannelConfig();
            fallback.setAgentCode(desc.agentCode());
            fallback.setEnabled(true);
            fallback.setDriverMode(AgentDriverMode.SANDBOX);
            fallback.setTokenGuideUrl(desc.defaultTokenGuideUrl());
            fallback.setHowToRecharge(desc.defaultHowToRecharge());
            fallback.setHowToGetToken(desc.defaultHowToGetToken());
            fallback.setEstimatedDuration(desc.estimatedDuration());
            fallback.setTimeoutSeconds(AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
            fallback.setSandboxStepDelayMs(AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
            fallback.setSortOrder(desc.sortOrder());
            fallback.setUpdatedAt(TimeFormatUtils.nowStandard());
            return fallback;
        });
    }

    private Map<String, String> loadSettingsMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (SystemSetting item : settingRepository.findAll()) {
            map.put(item.getSettingKey(), item.getSettingValue());
        }
        return map;
    }

    private void upsertSetting(String key, String value, String now) {
        settingRepository.save(new SystemSetting(key, value, now));
    }

    private List<String> parseStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STRING_LIST_TYPE);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<PortalDtos.NavLinkItem> parseNavLinks(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, NAV_LINK_LIST_TYPE);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String toJsonArray(Object listObj) {
        if (listObj == null) {
            return CardTaskConstants.EMPTY_JSON_ARRAY;
        }
        try {
            return objectMapper.writeValueAsString(listObj);
        } catch (Exception ex) {
            return CardTaskConstants.EMPTY_JSON_ARRAY;
        }
    }

    private String nonBlankOr(String candidate, String fallback) {
        return (candidate != null && !candidate.isBlank()) ? candidate.trim() : fallback;
    }

    private String trimToNull(String raw) {
        return (raw == null || raw.isBlank()) ? null : raw.trim();
    }

    private String nullToEmpty(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
