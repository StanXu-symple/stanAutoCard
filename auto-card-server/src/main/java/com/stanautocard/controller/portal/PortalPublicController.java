package com.stanautocard.controller.portal;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.service.CardKeyService;
import com.stanautocard.service.PortalSettingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 前台公共门户展示、工作台元数据与百条卡密状态批量查询控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.PUBLIC_BASE)
public class PortalPublicController {

    private final PortalSettingService portalSettingService;
    private final CardKeyService cardKeyService;

    public PortalPublicController(PortalSettingService portalSettingService, CardKeyService cardKeyService) {
        this.portalSettingService = portalSettingService;
        this.cardKeyService = cardKeyService;
    }

    /**
     * 获取门户首页聚合视图（品牌、首屏、导航、已启用业务线与上架套餐）。
     */
    @GetMapping(ApiRouteConstants.PUBLIC_PORTAL_OVERVIEW)
    public ApiResponse<PortalDtos.PortalOverviewResponse> getPortalOverview() {
        return ApiResponse.ok(portalSettingService.getPublicPortalOverview());
    }

    /**
     * 获取指定代充业务工作台（按编码或 /recharge/{slug} 标识）完整引导说明与动态凭据字段 Schema。
     */
    @GetMapping(ApiRouteConstants.PUBLIC_AGENT_WORKBENCH)
    public ApiResponse<PortalDtos.AgentWorkbenchResponse> getAgentWorkbench(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode
    ) {
        return ApiResponse.ok(portalSettingService.getPublicAgentWorkbench(agentCode));
    }

    /**
     * 按自定义站内路由路径（如 /claude 或 /recharge/gemini）精确解析对应代充类型工作台。
     */
    @GetMapping(ApiRouteConstants.PUBLIC_AGENT_RESOLVE)
    public ApiResponse<PortalDtos.AgentWorkbenchResponse> resolveWorkbenchByRoute(
            @RequestParam("routePath") String routePath
    ) {
        return ApiResponse.ok(portalSettingService.resolvePublicWorkbenchByRoute(routePath));
    }

    /**
     * 批量查询卡密状态（最多 100 张）。
     */
    @PostMapping(ApiRouteConstants.PUBLIC_BATCH_QUERY_CARDS)
    public ApiResponse<List<PortalDtos.CardPublicStatusItem>> batchQueryCards(
            @RequestBody PortalDtos.BatchQueryCardsRequest req
    ) {
        return ApiResponse.ok(cardKeyService.batchQueryPublicStatus(req));
    }
}
