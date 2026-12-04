package com.stanautocard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.CredentialFieldSpec;
import com.stanautocard.agent.common.registry.RechargeAgentManager;
import com.stanautocard.agent.common.service.GenericConfigurableRechargeAgent;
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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 门户站点配置、代充类型动态管理（含内置模块与自定义代充类型、动态路由跳转）及代充套餐管理服务。
 */
@Service
public class PortalSettingService {

    private static final TypeReference<List<String>> STRING_LIST_TYPE = new TypeReference<>() {
    };
    private static final TypeReference<List<PortalDtos.NavLinkItem>> NAV_LINK_LIST_TYPE = new TypeReference<>() {
    };
    private static final TypeReference<List<CredentialFieldSpec>> CRED_FIELD_LIST_TYPE = new TypeReference<>() {
    };

    /**
     * 严禁被代充类型占用的保留根路径前缀集合。
     */
    private static final Set<String> RESERVED_ROUTE_PREFIXES = Set.of(
            "/",
            "/api",
            "/admin",
            "/login",
            "/dashboard",
            "/plans",
            "/cards",
            "/tasks",
            "/agents",
            "/settings"
    );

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

    // ==================== 前台门户与路由解析接口 ====================

    /**
     * 组装前台门户首页聚合视图（仅暴露已启用代充类型及上架套餐，附带配置的跳转路由）。
     */
    @Transactional(readOnly = true)
    public PortalDtos.PortalOverviewResponse getPublicPortalOverview() {
        Map<String, String> settings = loadSettingsMap();
        List<PortalDtos.PublicAgentSummary> enabledAgents = listEnabledPublicAgents();
        Map<String, PortalDtos.PublicAgentSummary> enabledAgentMap = new LinkedHashMap<>();
        for (PortalDtos.PublicAgentSummary summary : enabledAgents) {
            enabledAgentMap.put(summary.agentCode(), summary);
        }

        String defaultBuyUrl = settings.getOrDefault(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        List<PortalDtos.PublicPlanView> publicPlans = planRepository.findByStatusOrderBySortOrderAscIdAsc(PlanStatus.ACTIVE)
                .stream()
                .filter(plan -> enabledAgentMap.containsKey(plan.getAgentCode()))
                .map(plan -> {
                    PortalDtos.PublicAgentSummary ag = enabledAgentMap.get(plan.getAgentCode());
                    return toPublicPlanView(plan, ag.agentName(), ag.routePath(), defaultBuyUrl);
                })
                .toList();

        String configuredPrimary = settings.getOrDefault(ConfigKeyConstants.SITE_PRIMARY_AGENT, GeminiAgentConstants.AGENT_CODE);
        if (!enabledAgentMap.containsKey(configuredPrimary) && !enabledAgents.isEmpty()) {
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
     * 按 /recharge/{slug} 标识或代充类型编码解析工作台配置（优先匹配 routePath，再回退匹配 agentCode）。
     */
    @Transactional(readOnly = true)
    public PortalDtos.AgentWorkbenchResponse getPublicAgentWorkbench(String codeOrSlug) {
        String trimmed = codeOrSlug == null ? "" : codeOrSlug.trim();
        String candidateRoute = AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + trimmed;
        AgentChannelConfig cfg = agentConfigRepository.findByRoutePath(candidateRoute)
                .or(() -> agentConfigRepository.findById(trimmed.toLowerCase(Locale.ROOT)))
                .orElseGet(() -> agentManager.findAgent(trimmed)
                        .map(a -> buildFallbackEntityFromBuiltin(a.descriptor()))
                        .orElseThrow(() -> new BusinessException(
                                HttpHeaderConstants.CODE_NOT_FOUND,
                                String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, codeOrSlug)
                        )));
        return buildPublicWorkbenchFromConfig(cfg);
    }

    /**
     * 按完整自定义站内路由（如 /claude 或 /recharge/gemini）精确解析工作台元数据。
     */
    @Transactional(readOnly = true)
    public PortalDtos.AgentWorkbenchResponse resolvePublicWorkbenchByRoute(String rawRoutePath) {
        String normalizedRoute = normalizeInternalOrExternalRoute(rawRoutePath, "");
        AgentChannelConfig cfg = agentConfigRepository.findByRoutePath(normalizedRoute)
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_NOT_FOUND,
                        String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, normalizedRoute)
                ));
        return buildPublicWorkbenchFromConfig(cfg);
    }

    /**
     * 统一按代充类型编码解析可执行 RechargeAgent 实例（无缝兼容内置模块与后台动态新增类型）。
     */
    @Transactional(readOnly = true)
    public RechargeAgent resolveExecutableAgent(String agentCode) {
        if (agentCode == null || agentCode.isBlank()) {
            throw new BusinessException(String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, agentCode));
        }
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        Optional<AgentChannelConfig> cfgOpt = agentConfigRepository.findById(normalized);

        Optional<RechargeAgent> builtinOpt = agentManager.findAgent(normalized);
        if (builtinOpt.isPresent()) {
            RechargeAgent builtin = builtinOpt.get();
            // 若管理员未自定义覆盖凭据字段，直接使用内置模块原生实现
            if (cfgOpt.isEmpty() || cfgOpt.get().getCredentialFieldsJson() == null
                    || cfgOpt.get().getCredentialFieldsJson().isBlank()) {
                return builtin;
            }
        }

        AgentChannelConfig cfg = cfgOpt.orElseThrow(() -> new BusinessException(
                HttpHeaderConstants.CODE_NOT_FOUND,
                String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, agentCode)
        ));
        return agentManager.createDynamicAgent(toEffectiveDescriptor(cfg));
    }

    /**
     * 构建供 Agent 执行引擎使用的已解密运行时配置快照。
     */
    @Transactional(readOnly = true)
    public AgentRuntimeConfig buildAgentRuntimeConfig(String agentCode) {
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        AgentChannelConfig cfg = getRequiredAgentConfig(normalized);
        AgentDescriptor desc = toEffectiveDescriptor(cfg);
        String decryptedApiKey = cryptoService.decrypt(cfg.getEncryptedApiKey());
        return new AgentRuntimeConfig(
                cfg.getDriverMode(),
                cfg.getUpstreamApiUrl(),
                decryptedApiKey,
                nonBlankOr(cfg.getTokenGuideUrl(), desc.defaultTokenGuideUrl()),
                cfg.getTimeoutSeconds() != null ? cfg.getTimeoutSeconds() : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS,
                cfg.getSandboxStepDelayMs() != null ? cfg.getSandboxStepDelayMs() : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS
        );
    }

    /**
     * 判断指定代充类型当前是否处于启用开放状态。
     */
    @Transactional(readOnly = true)
    public boolean isAgentEnabled(String agentCode) {
        return getRequiredAgentConfig(agentCode.trim().toLowerCase(Locale.ROOT)).isEnabled();
    }

    /**
     * 解密获取指定代充类型的异步回调验签密钥。
     */
    @Transactional(readOnly = true)
    public String getDecryptedCallbackSecret(String agentCode) {
        return agentConfigRepository.findById(agentCode.trim().toLowerCase(Locale.ROOT))
                .map(cfg -> cryptoService.decrypt(cfg.getEncryptedCallbackSecret()))
                .orElse(null);
    }

    /**
     * 解析代充类型的显示名称。
     */
    @Transactional(readOnly = true)
    public String resolveAgentName(String agentCode) {
        if (agentCode == null || agentCode.isBlank()) {
            return "";
        }
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        return agentConfigRepository.findById(normalized)
                .map(cfg -> nonBlankOr(cfg.getAgentName(), normalized))
                .orElseGet(() -> agentManager.findAgent(normalized)
                        .map(a -> a.descriptor().agentName())
                        .orElse(agentCode));
    }

    /**
     * 解析代充类型的跳转路由路径。
     */
    @Transactional(readOnly = true)
    public String resolveAgentRoutePath(String agentCode) {
        if (agentCode == null || agentCode.isBlank()) {
            return AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + GeminiAgentConstants.AGENT_CODE;
        }
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        return agentConfigRepository.findById(normalized)
                .map(cfg -> nonBlankOr(cfg.getRoutePath(), AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + normalized))
                .orElse(AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + normalized);
    }

    // ==================== 管理后台：代充类型动态增删改与快速启停 ====================

    /**
     * 查询全部代充类型（包含内置模块与管理员动态新增的代充类型）。
     */
    @Transactional(readOnly = true)
    public List<AdminDtos.AdminAgentConfigView> listAdminAgentConfigs() {
        List<AgentChannelConfig> allConfigs = agentConfigRepository.findAllByOrderBySortOrderAscAgentCodeAsc();
        Map<String, AgentChannelConfig> configMap = new LinkedHashMap<>();
        for (AgentChannelConfig cfg : allConfigs) {
            configMap.put(cfg.getAgentCode(), cfg);
        }
        for (RechargeAgent builtin : agentManager.listAllAgents()) {
            configMap.putIfAbsent(builtin.descriptor().agentCode(), buildFallbackEntityFromBuiltin(builtin.descriptor()));
        }

        return configMap.values().stream()
                .sorted(Comparator.comparingInt((AgentChannelConfig c) -> c.getSortOrder() != null ? c.getSortOrder() : CardTaskConstants.DEFAULT_SORT_ORDER)
                        .thenComparing(AgentChannelConfig::getAgentCode))
                .map(this::buildAdminAgentView)
                .toList();
    }

    /**
     * 后台动态新增自定义代充类型（如新增 Claude 代充 / Cursor 代充，绑定自定义路由如 /recharge/claude）。
     */
    @Transactional
    public AdminDtos.AdminAgentConfigView createAgentType(AdminDtos.CreateAgentTypeRequest req) {
        String normalizedCode = req.agentCode().trim().toLowerCase(Locale.ROOT);
        if (!normalizedCode.matches(CardTaskConstants.AGENT_CODE_PATTERN)) {
            throw new BusinessException(MessageConstants.ERR_AGENT_CODE_INVALID);
        }
        if (agentConfigRepository.existsById(normalizedCode) || agentManager.isRegistered(normalizedCode)) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_CODE_DUPLICATE, normalizedCode));
        }

        String routePath = normalizeAndValidateRoutePath(req.routePath(), normalizedCode);
        ensureRouteNotConflicting(routePath, normalizedCode);

        List<CredentialFieldSpec> credFields = (req.credentialFields() != null && !req.credentialFields().isEmpty())
                ? req.credentialFields()
                : GenericConfigurableRechargeAgent.defaultCredentialFields();

        String now = TimeFormatUtils.nowStandard();
        AgentChannelConfig cfg = new AgentChannelConfig();
        cfg.setAgentCode(normalizedCode);
        cfg.setAgentName(req.agentName().trim());
        cfg.setRoutePath(routePath);
        cfg.setBuiltinFlag(false);
        cfg.setBrandBadge(nonBlankOr(req.brandBadge(), normalizedCode.toUpperCase(Locale.ROOT)));
        cfg.setSubtitle(nonBlankOr(req.subtitle(), req.agentName().trim()));
        cfg.setEnabled(req.enabled());
        cfg.setDriverMode(req.driverMode() != null ? req.driverMode() : AgentDriverMode.SANDBOX);
        cfg.setUpstreamApiUrl(trimToNull(req.upstreamApiUrl()));
        if (req.newApiKey() != null && !req.newApiKey().isBlank()) {
            cfg.setEncryptedApiKey(cryptoService.encrypt(req.newApiKey().trim()));
        }
        if (req.newCallbackSecret() != null && !req.newCallbackSecret().isBlank()) {
            cfg.setEncryptedCallbackSecret(cryptoService.encrypt(req.newCallbackSecret().trim()));
        }
        cfg.setTokenGuideUrl(trimToNull(req.tokenGuideUrl()));
        cfg.setHowToRecharge(nonBlankOr(req.howToRecharge(), CardTaskConstants.DEFAULT_DYNAMIC_HOW_TO_RECHARGE));
        cfg.setHowToGetToken(nonBlankOr(req.howToGetToken(), CardTaskConstants.DEFAULT_DYNAMIC_HOW_TO_GET_TOKEN));
        cfg.setEstimatedDuration(nonBlankOr(req.estimatedDuration(), CardTaskConstants.DEFAULT_DYNAMIC_DURATION));
        cfg.setHighlightBadgesJson(toJsonArray(req.highlightBadges()));
        cfg.setCredentialFieldsJson(toJsonArray(credFields));
        cfg.setTimeoutSeconds(req.timeoutSeconds() != null && req.timeoutSeconds() > 0
                ? req.timeoutSeconds()
                : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
        cfg.setSandboxStepDelayMs(req.sandboxStepDelayMs() != null && req.sandboxStepDelayMs() >= 0
                ? req.sandboxStepDelayMs()
                : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
        cfg.setSortOrder(req.sortOrder() != null ? req.sortOrder() : CardTaskConstants.DEFAULT_SORT_ORDER);
        cfg.setUpdatedAt(now);

        return buildAdminAgentView(agentConfigRepository.save(cfg));
    }

    /**
     * 一键动态开启或关闭指定代充类型的门户与核销入口。
     */
    @Transactional
    public AdminDtos.AdminAgentConfigView toggleAgentEnabled(String agentCode, boolean enabled) {
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        AgentChannelConfig cfg = getRequiredAgentConfig(normalized);
        cfg.setEnabled(enabled);
        cfg.setUpdatedAt(TimeFormatUtils.nowStandard());
        return buildAdminAgentView(agentConfigRepository.save(cfg));
    }

    /**
     * 更新指定代充类型的展示信息、跳转路由、凭据表单与加密通道配置。
     */
    @Transactional
    public AdminDtos.AdminAgentConfigView updateAgentConfig(String agentCode, AdminDtos.UpdateAgentConfigRequest req) {
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        AgentChannelConfig cfg = getRequiredAgentConfig(normalized);
        AgentDescriptor currentDesc = toEffectiveDescriptor(cfg);

        String routePath = normalizeAndValidateRoutePath(
                nonBlankOr(req.routePath(), cfg.getRoutePath()),
                normalized
        );
        ensureRouteNotConflicting(routePath, normalized);

        cfg.setAgentName(nonBlankOr(req.agentName(), currentDesc.agentName()));
        cfg.setRoutePath(routePath);
        cfg.setBrandBadge(nonBlankOr(req.brandBadge(), currentDesc.brandBadge()));
        cfg.setSubtitle(nonBlankOr(req.subtitle(), currentDesc.subtitle()));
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

        cfg.setTokenGuideUrl(trimToNull(req.tokenGuideUrl()));
        cfg.setHowToRecharge(nonBlankOr(req.howToRecharge(), currentDesc.defaultHowToRecharge()));
        cfg.setHowToGetToken(nonBlankOr(req.howToGetToken(), currentDesc.defaultHowToGetToken()));
        cfg.setEstimatedDuration(nonBlankOr(req.estimatedDuration(), currentDesc.estimatedDuration()));
        if (req.highlightBadges() != null) {
            cfg.setHighlightBadgesJson(toJsonArray(req.highlightBadges()));
        }
        if (!cfg.isBuiltinFlag() && req.credentialFields() != null && !req.credentialFields().isEmpty()) {
            cfg.setCredentialFieldsJson(toJsonArray(req.credentialFields()));
        }
        cfg.setTimeoutSeconds(req.timeoutSeconds() != null && req.timeoutSeconds() > 0
                ? req.timeoutSeconds()
                : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
        cfg.setSandboxStepDelayMs(req.sandboxStepDelayMs() != null && req.sandboxStepDelayMs() >= 0
                ? req.sandboxStepDelayMs()
                : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
        cfg.setSortOrder(req.sortOrder() != null ? req.sortOrder() : currentDesc.sortOrder());
        cfg.setUpdatedAt(TimeFormatUtils.nowStandard());

        return buildAdminAgentView(agentConfigRepository.save(cfg));
    }

    /**
     * 删除管理员动态新增的代充类型（保护系统内置模块及已绑定套餐/卡密的代充类型）。
     */
    @Transactional
    public void deleteAgentType(String agentCode) {
        String normalized = agentCode.trim().toLowerCase(Locale.ROOT);
        AgentChannelConfig cfg = getRequiredAgentConfig(normalized);
        if (cfg.isBuiltinFlag() || agentManager.isRegistered(normalized)) {
            throw new BusinessException(MessageConstants.ERR_BUILTIN_AGENT_CANNOT_DELETE);
        }
        long planCount = planRepository.countByAgentCode(normalized);
        long cardCount = cardKeyRepository.countByAgentCode(normalized);
        if (planCount > 0 || cardCount > 0) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_HAS_PLANS_OR_CARDS, planCount, cardCount));
        }
        agentConfigRepository.delete(cfg);
    }

    @Transactional(readOnly = true)
    public AgentHealthStatus checkAgentHealth(String agentCode) {
        RechargeAgent agent = resolveExecutableAgent(agentCode);
        return agent.checkHealth(buildAgentRuntimeConfig(agent.descriptor().agentCode()));
    }

    // ==================== 管理后台：门户站点配置与套餐 CRUD ====================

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

    @Transactional(readOnly = true)
    public List<AdminDtos.AdminPlanView> listAdminPlans() {
        return planRepository.findAllByOrderBySortOrderAscIdAsc()
                .stream()
                .map(this::toAdminPlanView)
                .toList();
    }

    @Transactional
    public AdminDtos.AdminPlanView createPlan(AdminDtos.SavePlanRequest req) {
        AgentChannelConfig agentCfg = getRequiredAgentConfig(req.agentCode().trim().toLowerCase(Locale.ROOT));
        String now = TimeFormatUtils.nowStandard();

        RechargePlan plan = new RechargePlan();
        applyPlanFields(plan, agentCfg.getAgentCode(), req);
        plan.setCreatedAt(now);
        plan.setUpdatedAt(now);
        return toAdminPlanView(planRepository.save(plan));
    }

    @Transactional
    public AdminDtos.AdminPlanView updatePlan(Long id, AdminDtos.SavePlanRequest req) {
        RechargePlan plan = planRepository.findById(id)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_PLAN_NOT_FOUND));
        AgentChannelConfig agentCfg = getRequiredAgentConfig(req.agentCode().trim().toLowerCase(Locale.ROOT));

        applyPlanFields(plan, agentCfg.getAgentCode(), req);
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

    @Transactional(readOnly = true)
    public RechargePlan getRequiredPlan(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_PLAN_NOT_FOUND));
    }

    // ==================== 内部组装与路由校验方法 ====================

    private PortalDtos.AgentWorkbenchResponse buildPublicWorkbenchFromConfig(AgentChannelConfig cfg) {
        AgentDescriptor desc = toEffectiveDescriptor(cfg);
        if (!cfg.isEnabled()) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_DISABLED, desc.agentName()));
        }

        Map<String, String> settings = loadSettingsMap();
        String defaultBuyUrl = settings.getOrDefault(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        String supportUrl = settings.getOrDefault(ConfigKeyConstants.SITE_SUPPORT_URL, PortalSeedConstants.DEFAULT_SUPPORT_URL);
        String routePath = nonBlankOr(cfg.getRoutePath(), AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + desc.agentCode());

        List<PortalDtos.PublicPlanView> plans = planRepository
                .findByAgentCodeAndStatusOrderBySortOrderAscIdAsc(desc.agentCode(), PlanStatus.ACTIVE)
                .stream()
                .map(plan -> toPublicPlanView(plan, desc.agentName(), routePath, defaultBuyUrl))
                .toList();

        return new PortalDtos.AgentWorkbenchResponse(
                desc.agentCode(),
                desc.agentName(),
                routePath,
                desc.brandBadge(),
                desc.subtitle(),
                nonBlankOr(cfg.getEstimatedDuration(), desc.estimatedDuration()),
                cfg.getTokenGuideUrl() != null ? cfg.getTokenGuideUrl() : desc.defaultTokenGuideUrl(),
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

    private List<PortalDtos.PublicAgentSummary> listEnabledPublicAgents() {
        List<AgentChannelConfig> allConfigs = agentConfigRepository.findAllByOrderBySortOrderAscAgentCodeAsc();
        Map<String, AgentChannelConfig> map = new LinkedHashMap<>();
        for (AgentChannelConfig cfg : allConfigs) {
            map.put(cfg.getAgentCode(), cfg);
        }
        for (RechargeAgent builtin : agentManager.listAllAgents()) {
            map.putIfAbsent(builtin.descriptor().agentCode(), buildFallbackEntityFromBuiltin(builtin.descriptor()));
        }

        return map.values().stream()
                .filter(AgentChannelConfig::isEnabled)
                .sorted(Comparator.comparingInt((AgentChannelConfig c) -> c.getSortOrder() != null ? c.getSortOrder() : CardTaskConstants.DEFAULT_SORT_ORDER)
                        .thenComparing(AgentChannelConfig::getAgentCode))
                .map(cfg -> {
                    AgentDescriptor desc = toEffectiveDescriptor(cfg);
                    String routePath = nonBlankOr(cfg.getRoutePath(), AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + desc.agentCode());
                    return new PortalDtos.PublicAgentSummary(
                            desc.agentCode(),
                            desc.agentName(),
                            routePath,
                            desc.brandBadge(),
                            desc.subtitle(),
                            desc.estimatedDuration(),
                            desc.highlightBadges()
                    );
                })
                .toList();
    }

    private AgentDescriptor toEffectiveDescriptor(AgentChannelConfig cfg) {
        Optional<RechargeAgent> builtinOpt = agentManager.findAgent(cfg.getAgentCode());
        if (builtinOpt.isPresent()) {
            AgentDescriptor base = builtinOpt.get().descriptor();
            List<String> badges = parseStringList(cfg.getHighlightBadgesJson());
            List<CredentialFieldSpec> customFields = parseCredentialFields(cfg.getCredentialFieldsJson());
            return new AgentDescriptor(
                    base.agentCode(),
                    nonBlankOr(cfg.getAgentName(), base.agentName()),
                    nonBlankOr(cfg.getBrandBadge(), base.brandBadge()),
                    nonBlankOr(cfg.getSubtitle(), base.subtitle()),
                    cfg.getSortOrder() != null ? cfg.getSortOrder() : base.sortOrder(),
                    nonBlankOr(cfg.getEstimatedDuration(), base.estimatedDuration()),
                    cfg.getTokenGuideUrl() != null ? cfg.getTokenGuideUrl() : base.defaultTokenGuideUrl(),
                    nonBlankOr(cfg.getHowToRecharge(), base.defaultHowToRecharge()),
                    nonBlankOr(cfg.getHowToGetToken(), base.defaultHowToGetToken()),
                    badges.isEmpty() ? base.highlightBadges() : badges,
                    customFields.isEmpty() ? base.credentialFields() : customFields
            );
        }

        List<CredentialFieldSpec> fields = parseCredentialFields(cfg.getCredentialFieldsJson());
        if (fields.isEmpty()) {
            fields = GenericConfigurableRechargeAgent.defaultCredentialFields();
        }
        return new AgentDescriptor(
                cfg.getAgentCode(),
                nonBlankOr(cfg.getAgentName(), cfg.getAgentCode()),
                nonBlankOr(cfg.getBrandBadge(), cfg.getAgentCode().toUpperCase(Locale.ROOT)),
                nonBlankOr(cfg.getSubtitle(), nonBlankOr(cfg.getAgentName(), cfg.getAgentCode())),
                cfg.getSortOrder() != null ? cfg.getSortOrder() : CardTaskConstants.DEFAULT_SORT_ORDER,
                nonBlankOr(cfg.getEstimatedDuration(), CardTaskConstants.DEFAULT_DYNAMIC_DURATION),
                cfg.getTokenGuideUrl() != null ? cfg.getTokenGuideUrl() : "",
                nonBlankOr(cfg.getHowToRecharge(), CardTaskConstants.DEFAULT_DYNAMIC_HOW_TO_RECHARGE),
                nonBlankOr(cfg.getHowToGetToken(), CardTaskConstants.DEFAULT_DYNAMIC_HOW_TO_GET_TOKEN),
                parseStringList(cfg.getHighlightBadgesJson()),
                fields
        );
    }

    private AdminDtos.AdminAgentConfigView buildAdminAgentView(AgentChannelConfig cfg) {
        AgentDescriptor desc = toEffectiveDescriptor(cfg);
        RechargeAgent executable = resolveExecutableFromConfig(cfg, desc);
        AgentRuntimeConfig runtimeCfg = new AgentRuntimeConfig(
                cfg.getDriverMode(),
                cfg.getUpstreamApiUrl(),
                cryptoService.decrypt(cfg.getEncryptedApiKey()),
                desc.defaultTokenGuideUrl(),
                cfg.getTimeoutSeconds() != null ? cfg.getTimeoutSeconds() : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS,
                cfg.getSandboxStepDelayMs() != null ? cfg.getSandboxStepDelayMs() : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS
        );
        AgentHealthStatus health = executable.checkHealth(runtimeCfg);
        boolean hasApiKey = cfg.getEncryptedApiKey() != null && !cfg.getEncryptedApiKey().isBlank();
        boolean hasCallbackSecret = cfg.getEncryptedCallbackSecret() != null && !cfg.getEncryptedCallbackSecret().isBlank();
        String routePath = nonBlankOr(cfg.getRoutePath(), AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + cfg.getAgentCode());
        boolean isBuiltin = cfg.isBuiltinFlag() || agentManager.isRegistered(cfg.getAgentCode());

        return new AdminDtos.AdminAgentConfigView(
                desc.agentCode(),
                desc.agentName(),
                routePath,
                isBuiltin,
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
                desc.defaultTokenGuideUrl(),
                desc.defaultHowToRecharge(),
                desc.defaultHowToGetToken(),
                desc.estimatedDuration(),
                desc.highlightBadges(),
                cfg.getTimeoutSeconds(),
                cfg.getSandboxStepDelayMs(),
                cfg.getSortOrder(),
                planRepository.countByAgentCode(desc.agentCode()),
                cardKeyRepository.countByAgentCode(desc.agentCode()),
                health.healthy(),
                health.detail(),
                desc.credentialFields(),
                cfg.getUpdatedAt()
        );
    }

    private RechargeAgent resolveExecutableFromConfig(AgentChannelConfig cfg, AgentDescriptor desc) {
        Optional<RechargeAgent> builtinOpt = agentManager.findAgent(cfg.getAgentCode());
        if (builtinOpt.isPresent()
                && (cfg.getCredentialFieldsJson() == null || cfg.getCredentialFieldsJson().isBlank())) {
            return builtinOpt.get();
        }
        return agentManager.createDynamicAgent(desc);
    }

    private AgentChannelConfig getRequiredAgentConfig(String normalizedAgentCode) {
        return agentConfigRepository.findById(normalizedAgentCode)
                .orElseGet(() -> agentManager.findAgent(normalizedAgentCode)
                        .map(a -> agentConfigRepository.save(buildFallbackEntityFromBuiltin(a.descriptor())))
                        .orElseThrow(() -> new BusinessException(
                                HttpHeaderConstants.CODE_NOT_FOUND,
                                String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, normalizedAgentCode)
                        )));
    }

    private AgentChannelConfig buildFallbackEntityFromBuiltin(AgentDescriptor desc) {
        AgentChannelConfig fallback = new AgentChannelConfig();
        fallback.setAgentCode(desc.agentCode());
        fallback.setAgentName(desc.agentName());
        fallback.setBrandBadge(desc.brandBadge());
        fallback.setSubtitle(desc.subtitle());
        fallback.setRoutePath(AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + desc.agentCode());
        fallback.setBuiltinFlag(true);
        fallback.setEnabled(true);
        fallback.setDriverMode(AgentDriverMode.SANDBOX);
        fallback.setTokenGuideUrl(desc.defaultTokenGuideUrl());
        fallback.setHowToRecharge(desc.defaultHowToRecharge());
        fallback.setHowToGetToken(desc.defaultHowToGetToken());
        fallback.setEstimatedDuration(desc.estimatedDuration());
        fallback.setHighlightBadgesJson(toJsonArray(desc.highlightBadges()));
        fallback.setTimeoutSeconds(AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
        fallback.setSandboxStepDelayMs(AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
        fallback.setSortOrder(desc.sortOrder());
        fallback.setUpdatedAt(TimeFormatUtils.nowStandard());
        return fallback;
    }

    private String normalizeInternalOrExternalRoute(String rawRoute, String agentCodeFallback) {
        String candidate = (rawRoute == null || rawRoute.isBlank())
                ? AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + agentCodeFallback
                : rawRoute.trim();
        if (candidate.startsWith(CardTaskConstants.HTTP_SCHEME_PREFIX)
                || candidate.startsWith(CardTaskConstants.HTTPS_SCHEME_PREFIX)) {
            return candidate;
        }
        if (!candidate.startsWith("/")) {
            candidate = "/" + candidate;
        }
        while (candidate.length() > 1 && candidate.endsWith("/")) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        return candidate;
    }

    private String normalizeAndValidateRoutePath(String rawRoute, String agentCode) {
        String route = normalizeInternalOrExternalRoute(rawRoute, agentCode);
        if (route.startsWith(CardTaskConstants.HTTP_SCHEME_PREFIX)
                || route.startsWith(CardTaskConstants.HTTPS_SCHEME_PREFIX)) {
            return route;
        }
        if (route.contains(" ") || "/".equals(route) || "/recharge".equalsIgnoreCase(route)) {
            throw new BusinessException(MessageConstants.ERR_ROUTE_PATH_INVALID);
        }
        for (String reserved : RESERVED_ROUTE_PREFIXES) {
            if ("/".equals(reserved)) {
                continue;
            }
            if (route.equalsIgnoreCase(reserved) || route.toLowerCase(Locale.ROOT).startsWith(reserved + "/")) {
                throw new BusinessException(MessageConstants.ERR_ROUTE_PATH_INVALID);
            }
        }
        return route;
    }

    private void ensureRouteNotConflicting(String routePath, String currentAgentCode) {
        if (routePath.startsWith(CardTaskConstants.HTTP_SCHEME_PREFIX)
                || routePath.startsWith(CardTaskConstants.HTTPS_SCHEME_PREFIX)) {
            return;
        }
        agentConfigRepository.findByRoutePath(routePath).ifPresent(existing -> {
            if (!existing.getAgentCode().equalsIgnoreCase(currentAgentCode)) {
                throw new BusinessException(
                        String.format(MessageConstants.ERR_ROUTE_PATH_CONFLICT, routePath, existing.getAgentCode())
                );
            }
        });
    }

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

    private PortalDtos.PublicPlanView toPublicPlanView(
            RechargePlan plan,
            String agentName,
            String agentRoutePath,
            String fallbackBuyUrl
    ) {
        return new PortalDtos.PublicPlanView(
                plan.getId(),
                plan.getAgentCode(),
                agentName,
                agentRoutePath,
                plan.getPlanName(),
                plan.getTierCode(),
                plan.getPriceText(),
                plan.getBadgeText(),
                plan.getDescription(),
                parseStringList(plan.getFeaturesJson()),
                nonBlankOr(plan.getBuyUrl(), fallbackBuyUrl)
        );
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

    private List<CredentialFieldSpec> parseCredentialFields(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, CRED_FIELD_LIST_TYPE);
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
