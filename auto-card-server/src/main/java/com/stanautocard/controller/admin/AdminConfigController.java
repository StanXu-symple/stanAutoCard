package com.stanautocard.controller.admin;

import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.service.PortalSettingService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台代充类型动态管理（新增、启停、路由配置、加密通道配置）与门户全局站点设置控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.ADMIN_BASE)
public class AdminConfigController {

    private final PortalSettingService portalSettingService;

    public AdminConfigController(PortalSettingService portalSettingService) {
        this.portalSettingService = portalSettingService;
    }

    /**
     * 枚举全部内置与动态新增的代充类型及其路由与通道配置。
     */
    @GetMapping(ApiRouteConstants.ADMIN_AGENTS)
    public ApiResponse<List<AdminDtos.AdminAgentConfigView>> listAgents() {
        return ApiResponse.ok(portalSettingService.listAdminAgentConfigs());
    }

    /**
     * 动态新增自定义代充业务类型（如新增 Claude 代充、Cursor 代充等）。
     */
    @PostMapping(ApiRouteConstants.ADMIN_AGENTS)
    public ApiResponse<AdminDtos.AdminAgentConfigView> createAgentType(
            @Valid @RequestBody AdminDtos.CreateAgentTypeRequest req
    ) {
        return ApiResponse.ok(portalSettingService.createAgentType(req));
    }

    /**
     * 一键动态开启或关闭指定代充类型入口。
     */
    @PatchMapping(ApiRouteConstants.ADMIN_AGENT_TOGGLE)
    public ApiResponse<AdminDtos.AdminAgentConfigView> toggleAgentEnabled(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode,
            @RequestBody AdminDtos.ToggleAgentRequest req
    ) {
        return ApiResponse.ok(portalSettingService.toggleAgentEnabled(agentCode, req.enabled()));
    }

    /**
     * 更新指定代充类型的名称、跳转路由、凭据字段与加密上游密钥。
     */
    @PutMapping(ApiRouteConstants.ADMIN_AGENT_CONFIG)
    public ApiResponse<AdminDtos.AdminAgentConfigView> updateAgentConfig(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode,
            @Valid @RequestBody AdminDtos.UpdateAgentConfigRequest req
    ) {
        return ApiResponse.ok(portalSettingService.updateAgentConfig(agentCode, req));
    }

    /**
     * 删除动态新增的自定义代充类型。
     */
    @DeleteMapping(ApiRouteConstants.ADMIN_AGENT_BY_CODE)
    public ApiResponse<Void> deleteAgentType(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode
    ) {
        portalSettingService.deleteAgentType(agentCode);
        return ApiResponse.ok(null);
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
