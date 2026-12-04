package com.stanautocard.controller.callback;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.service.RechargeWorkflowService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 外部上游代充网关异步回调通知控制器。
 * 归属独立管理与回调端口，在公共门户端口被双层拦截屏蔽。
 */
@RestController
@RequestMapping(ApiRouteConstants.CALLBACK_BASE)
public class AgentCallbackController {

    private final RechargeWorkflowService rechargeWorkflowService;

    public AgentCallbackController(RechargeWorkflowService rechargeWorkflowService) {
        this.rechargeWorkflowService = rechargeWorkflowService;
    }

    /**
     * 接收指定 Agent 上游通道的异步结果回调。
     */
    @PostMapping(ApiRouteConstants.CALLBACK_AGENT_NOTIFY)
    public ApiResponse<PortalDtos.TaskProgressResponse> onAgentCallback(
            @PathVariable(ApiRouteConstants.PATH_VAR_AGENT_CODE) String agentCode,
            @RequestHeader(value = HttpHeaderConstants.CALLBACK_SECRET_HEADER, required = false) String callbackSecret,
            @RequestBody String rawJsonBody
    ) {
        return ApiResponse.ok(rechargeWorkflowService.handleAgentCallback(agentCode, callbackSecret, rawJsonBody));
    }
}
