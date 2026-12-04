package com.stanautocard.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.registry.RechargeAgentManager;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.constant.AgentSpiConstants;
import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.ConfigKeyConstants;
import com.stanautocard.constant.GeminiAgentConstants;
import com.stanautocard.constant.GptAgentConstants;
import com.stanautocard.constant.PortalSeedConstants;
import com.stanautocard.model.entity.AdminAccount;
import com.stanautocard.model.entity.AgentChannelConfig;
import com.stanautocard.model.entity.RechargePlan;
import com.stanautocard.model.entity.SystemSetting;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.PlanStatus;
import com.stanautocard.repository.AdminAccountRepository;
import com.stanautocard.repository.AgentChannelConfigRepository;
import com.stanautocard.repository.RechargePlanRepository;
import com.stanautocard.repository.SystemSettingRepository;
import com.stanautocard.util.TimeFormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 系统启动幂等平滑迁移与数据播种执行器。
 * 1. 自动为存量 SQLite 数据库补齐新增的代充类型与路由字段，确保线上无损热升级；
 * 2. 初始化管理员账户、门户默认配置、内置代充类型及示例套餐档位。
 */
@Component
public class DataBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataBootstrapRunner.class);

    private final JdbcTemplate jdbcTemplate;
    private final AdminAccountRepository adminAccountRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final AgentChannelConfigRepository agentChannelConfigRepository;
    private final RechargePlanRepository rechargePlanRepository;
    private final RechargeAgentManager agentManager;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final String initialAdminUsername;
    private final String initialAdminPassword;

    public DataBootstrapRunner(
            JdbcTemplate jdbcTemplate,
            AdminAccountRepository adminAccountRepository,
            SystemSettingRepository systemSettingRepository,
            AgentChannelConfigRepository agentChannelConfigRepository,
            RechargePlanRepository rechargePlanRepository,
            RechargeAgentManager agentManager,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper,
            @Value(ConfigKeyConstants.PROP_ADMIN_USERNAME) String initialAdminUsername,
            @Value(ConfigKeyConstants.PROP_ADMIN_PASSWORD) String initialAdminPassword
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.adminAccountRepository = adminAccountRepository;
        this.systemSettingRepository = systemSettingRepository;
        this.agentChannelConfigRepository = agentChannelConfigRepository;
        this.rechargePlanRepository = rechargePlanRepository;
        this.agentManager = agentManager;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.initialAdminUsername = initialAdminUsername;
        this.initialAdminPassword = initialAdminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        migrateAgentChannelTableColumnsIfNeeded();
        seedInitialAdminIfAbsent();
        seedPortalSettingsIfAbsent();
        seedOrUpgradeBuiltinAgentConfigs();
        seedDefaultPlansIfEmpty();
    }

    /**
     * 检查存量 SQLite 表结构并自动补齐动态代充类型与路由列，保证旧库升级零中断。
     */
    private void migrateAgentChannelTableColumnsIfNeeded() {
        Set<String> existingCols = new HashSet<>();
        jdbcTemplate.query("PRAGMA table_info(agent_channel_configs)", rs -> {
            String colName = rs.getString("name");
            if (colName != null) {
                existingCols.add(colName.toLowerCase(Locale.ROOT));
            }
        });

        addColumnIfAbsent(existingCols, "agent_name", "ALTER TABLE agent_channel_configs ADD COLUMN agent_name TEXT");
        addColumnIfAbsent(existingCols, "brand_badge", "ALTER TABLE agent_channel_configs ADD COLUMN brand_badge TEXT");
        addColumnIfAbsent(existingCols, "subtitle", "ALTER TABLE agent_channel_configs ADD COLUMN subtitle TEXT");
        addColumnIfAbsent(existingCols, "route_path", "ALTER TABLE agent_channel_configs ADD COLUMN route_path TEXT");
        addColumnIfAbsent(existingCols, "builtin_flag", "ALTER TABLE agent_channel_configs ADD COLUMN builtin_flag INTEGER NOT NULL DEFAULT 0");
        addColumnIfAbsent(existingCols, "highlight_badges_json", "ALTER TABLE agent_channel_configs ADD COLUMN highlight_badges_json TEXT NOT NULL DEFAULT '[]'");
        addColumnIfAbsent(existingCols, "credential_fields_json", "ALTER TABLE agent_channel_configs ADD COLUMN credential_fields_json TEXT");
    }

    private void addColumnIfAbsent(Set<String> existingCols, String colName, String ddl) {
        if (!existingCols.contains(colName)) {
            jdbcTemplate.execute(ddl);
            log.info("已完成 SQLite 平滑结构升级，新增字段: agent_channel_configs.{}", colName);
        }
    }

    private void seedInitialAdminIfAbsent() {
        if (adminAccountRepository.count() > 0) {
            return;
        }
        String now = TimeFormatUtils.nowStandard();
        String username = (initialAdminUsername == null || initialAdminUsername.isBlank())
                ? ConfigKeyConstants.DEFAULT_ADMIN_USERNAME
                : initialAdminUsername.trim();
        AdminAccount admin = new AdminAccount();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(initialAdminPassword));
        admin.setMustChangePassword(true);
        admin.setTokenVersion(1);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        adminAccountRepository.save(admin);
        log.info("已完成初始管理员账号播种: username={}（首次登录须修改初始密码）", username);
    }

    private void seedPortalSettingsIfAbsent() {
        String now = TimeFormatUtils.nowStandard();
        saveSettingIfMissing(ConfigKeyConstants.SITE_BRAND_NAME, PortalSeedConstants.DEFAULT_BRAND_NAME, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_HERO_TITLE, PortalSeedConstants.DEFAULT_HERO_TITLE, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_HERO_SUBTITLE, PortalSeedConstants.DEFAULT_HERO_SUBTITLE, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_PRIMARY_AGENT, GeminiAgentConstants.AGENT_CODE, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_BUY_CARD_URL, PortalSeedConstants.DEFAULT_BUY_CARD_URL, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_TUTORIAL_URL, PortalSeedConstants.DEFAULT_TUTORIAL_URL, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_SUPPORT_URL, PortalSeedConstants.DEFAULT_SUPPORT_URL, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_FEATURE_INTRO_URL, PortalSeedConstants.DEFAULT_FEATURE_INTRO_URL, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_FOOTER_COPYRIGHT, PortalSeedConstants.DEFAULT_FOOTER_COPYRIGHT, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_DISCLAIMER_TEXT, PortalSeedConstants.DEFAULT_DISCLAIMER, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_NOTICE_BANNER, PortalSeedConstants.DEFAULT_EMPTY_NOTICE, now);
        saveSettingIfMissing(ConfigKeyConstants.SITE_NAV_LINKS_JSON, PortalSeedConstants.DEFAULT_NAV_LINKS_JSON, now);
    }

    private void saveSettingIfMissing(String key, String defaultValue, String now) {
        if (!systemSettingRepository.existsById(key)) {
            systemSettingRepository.save(new SystemSetting(key, defaultValue, now));
        }
    }

    /**
     * 播种或回填代码内置代充模块（如 gemini、gpt）的默认名称、路由与内置标记，同时保留管理员已改过的配置。
     */
    private void seedOrUpgradeBuiltinAgentConfigs() throws Exception {
        String now = TimeFormatUtils.nowStandard();
        for (RechargeAgent agent : agentManager.listAllAgents()) {
            AgentDescriptor desc = agent.descriptor();
            String defaultRoute = AgentSpiConstants.DEFAULT_RECHARGE_ROUTE_PREFIX + desc.agentCode();
            AgentChannelConfig cfg = agentChannelConfigRepository.findById(desc.agentCode()).orElse(null);

            if (cfg == null) {
                cfg = new AgentChannelConfig();
                cfg.setAgentCode(desc.agentCode());
                cfg.setAgentName(desc.agentName());
                cfg.setBrandBadge(desc.brandBadge());
                cfg.setSubtitle(desc.subtitle());
                cfg.setRoutePath(defaultRoute);
                cfg.setBuiltinFlag(true);
                cfg.setEnabled(true);
                cfg.setDriverMode(AgentDriverMode.SANDBOX);
                cfg.setTokenGuideUrl(desc.defaultTokenGuideUrl());
                cfg.setHowToRecharge(desc.defaultHowToRecharge());
                cfg.setHowToGetToken(desc.defaultHowToGetToken());
                cfg.setEstimatedDuration(desc.estimatedDuration());
                cfg.setHighlightBadgesJson(objectMapper.writeValueAsString(desc.highlightBadges()));
                cfg.setTimeoutSeconds(AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS);
                cfg.setSandboxStepDelayMs(AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS);
                cfg.setSortOrder(desc.sortOrder());
                cfg.setUpdatedAt(now);
                agentChannelConfigRepository.save(cfg);
                log.info("已初始化内置代充类型配置: code={}, route={}", desc.agentCode(), defaultRoute);
            } else {
                boolean touched = false;
                if (!cfg.isBuiltinFlag()) {
                    cfg.setBuiltinFlag(true);
                    touched = true;
                }
                if (cfg.getAgentName() == null || cfg.getAgentName().isBlank()) {
                    cfg.setAgentName(desc.agentName());
                    touched = true;
                }
                if (cfg.getBrandBadge() == null || cfg.getBrandBadge().isBlank()) {
                    cfg.setBrandBadge(desc.brandBadge());
                    touched = true;
                }
                if (cfg.getSubtitle() == null || cfg.getSubtitle().isBlank()) {
                    cfg.setSubtitle(desc.subtitle());
                    touched = true;
                }
                if (cfg.getRoutePath() == null || cfg.getRoutePath().isBlank()) {
                    cfg.setRoutePath(defaultRoute);
                    touched = true;
                }
                if (cfg.getHighlightBadgesJson() == null || cfg.getHighlightBadgesJson().isBlank()
                        || CardTaskConstants.EMPTY_JSON_ARRAY.equals(cfg.getHighlightBadgesJson())) {
                    cfg.setHighlightBadgesJson(objectMapper.writeValueAsString(desc.highlightBadges()));
                    touched = true;
                }
                if (touched) {
                    cfg.setUpdatedAt(now);
                    agentChannelConfigRepository.save(cfg);
                }
            }
        }
    }

    private void seedDefaultPlansIfEmpty() throws Exception {
        if (rechargePlanRepository.count() > 0) {
            return;
        }
        String now = TimeFormatUtils.nowStandard();

        RechargePlan geminiPro = new RechargePlan();
        geminiPro.setAgentCode(GeminiAgentConstants.AGENT_CODE);
        geminiPro.setPlanName(PortalSeedConstants.PLAN_GEMINI_PRO_NAME);
        geminiPro.setTierCode(PortalSeedConstants.PLAN_GEMINI_PRO_TIER);
        geminiPro.setPriceText(PortalSeedConstants.PLAN_GEMINI_PRO_PRICE);
        geminiPro.setBadgeText(PortalSeedConstants.PLAN_BADGE_POPULAR);
        geminiPro.setDescription(PortalSeedConstants.PLAN_GEMINI_PRO_DESC);
        geminiPro.setFeaturesJson(objectMapper.writeValueAsString(PortalSeedConstants.PLAN_GEMINI_PRO_FEATURES));
        geminiPro.setBuyUrl(PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        geminiPro.setStatus(PlanStatus.ACTIVE);
        geminiPro.setSortOrder(10);
        geminiPro.setCreatedAt(now);
        geminiPro.setUpdatedAt(now);

        RechargePlan geminiUltra = new RechargePlan();
        geminiUltra.setAgentCode(GeminiAgentConstants.AGENT_CODE);
        geminiUltra.setPlanName(PortalSeedConstants.PLAN_GEMINI_ULTRA_NAME);
        geminiUltra.setTierCode(PortalSeedConstants.PLAN_GEMINI_ULTRA_TIER);
        geminiUltra.setPriceText(PortalSeedConstants.PLAN_GEMINI_ULTRA_PRICE);
        geminiUltra.setBadgeText(PortalSeedConstants.PLAN_BADGE_FLAGSHIP);
        geminiUltra.setDescription(PortalSeedConstants.PLAN_GEMINI_ULTRA_DESC);
        geminiUltra.setFeaturesJson(objectMapper.writeValueAsString(PortalSeedConstants.PLAN_GEMINI_ULTRA_FEATURES));
        geminiUltra.setBuyUrl(PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        geminiUltra.setStatus(PlanStatus.ACTIVE);
        geminiUltra.setSortOrder(20);
        geminiUltra.setCreatedAt(now);
        geminiUltra.setUpdatedAt(now);

        RechargePlan gptPlus = new RechargePlan();
        gptPlus.setAgentCode(GptAgentConstants.AGENT_CODE);
        gptPlus.setPlanName(PortalSeedConstants.PLAN_GPT_PLUS_NAME);
        gptPlus.setTierCode(PortalSeedConstants.PLAN_GPT_PLUS_TIER);
        gptPlus.setPriceText(PortalSeedConstants.PLAN_GPT_PLUS_PRICE);
        gptPlus.setBadgeText(PortalSeedConstants.PLAN_BADGE_STANDARD);
        gptPlus.setDescription(PortalSeedConstants.PLAN_GPT_PLUS_DESC);
        gptPlus.setFeaturesJson(objectMapper.writeValueAsString(PortalSeedConstants.PLAN_GPT_PLUS_FEATURES));
        gptPlus.setBuyUrl(PortalSeedConstants.DEFAULT_BUY_CARD_URL);
        gptPlus.setStatus(PlanStatus.ACTIVE);
        gptPlus.setSortOrder(30);
        gptPlus.setCreatedAt(now);
        gptPlus.setUpdatedAt(now);

        rechargePlanRepository.saveAll(List.of(geminiPro, geminiUltra, gptPlus));
        log.info("已完成默认代充套餐档位初始化播种（共 3 项）");
    }
}
