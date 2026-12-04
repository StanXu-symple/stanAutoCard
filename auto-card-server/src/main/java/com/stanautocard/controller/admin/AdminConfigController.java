package com.stanautocard.controller.admin;

import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.service.PortalSettingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台 Agent 模块加密通道配置与门户全局站点设置控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.ADMIN_BASE)
public class AdminConfigController {

    private final PortalSettingService portalSettingService;

    public AdminConfigController(PortalSettingService portalSettingService) {
        this.portalSettingService = portalSettingService;
    }

    /**
     * 枚举全部已挂载注册的代充 Agent 模块及其通道配置。
     */
    @GetMapping(ApiRouteConstants.ADMIN_AGENTS)
    public ApiResponse<List<AdminDtos.AdminAgentConfigView>> listAgents() {
        return ApiResponse.ok(portalSettingService.listAdminAgentConfigs());
    }

    /**
     * 更新指定代充 Agent 模块的启停状态、驱动模式与加密上游密钥。
     */
    @PutMapping(ApiRouteConstants.ADMIN_AGENT_CONFIG)
    public ApiResponse<AdminDtos.AdminAgentConfigView> updateAgentConfig(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode,
            @Valid @RequestBody AdminDtos.UpdateAgentConfigRequest req
    ) {
        return ApiResponse.ok(portalSettingService.updateAgentConfig(agentCode, req));
    }

    /**
     * 主动触发指定 Agent 模块健康巡检。
     */
    @GetMapping(ApiRouteConstants.ADMIN_AGENT_HEALTH)
    public ApiResponse<AgentHealthStatus> checkAgentHealth(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode
    ) {
        return ApiResponse.ok(portalSettingService.checkAgentHealth(agentCode));
    }

    /**
     * 获取门户全局文案、导航与外链配置。
     */
    @GetMapping(ApiRouteConstants.ADMIN_SETTINGS)
    public ApiResponse<AdminDtos.PortalSettingsDto> getPortalSettings() {
        return ApiResponse.ok(portalSettingService.getAdminPortalSettings());
    }

    /**
     * 保存门户全局文案、导航与外链配置。
     */
    @PutMapping(ApiRouteConstants.ADMIN_SETTINGS)
    public ApiResponse<AdminDtos.PortalSettingsDto> savePortalSettings(
            @Valid @RequestBody AdminDtos.PortalSettingsDto req
    ) {
        return ApiResponse.ok(portalSettingService.updateAdminPortalSettings(req));
    }
}
