package com.stanautocard.controller.portal;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.service.RechargeWorkflowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前台三步式自助代充核销工作流控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.PUBLIC_BASE)
public class RechargePublicController {

    private final RechargeWorkflowService rechargeWorkflowService;

    public RechargePublicController(RechargeWorkflowService rechargeWorkflowService) {
        this.rechargeWorkflowService = rechargeWorkflowService;
    }

    /**
     * 步骤 1：校验用户输入的充值卡密并返回匹配的业务线及套餐信息。
     */
    @PostMapping(ApiRouteConstants.PUBLIC_VERIFY_CARD)
    public ApiResponse<PortalDtos.VerifyCardResponse> verifyCard(
            @Valid @RequestBody PortalDtos.VerifyCardRequest req
    ) {
        PortalDtos.VerifyCardResponse resp = rechargeWorkflowService.verifyCard(req);
        return ApiResponse.ok(String.format(MessageConstants.MSG_CARD_VERIFIED_OK, resp.planName()), resp);
    }

    /**
     * 步骤 2：预检用户提交的目标账号或授权凭据合法性。
     */
    @PostMapping(ApiRouteConstants.PUBLIC_VALIDATE_CREDENTIAL)
    public ApiResponse<PortalDtos.ValidateCredentialResponse> validateCredential(
            @Valid @RequestBody PortalDtos.ValidateCredentialRequest req
    ) {
        return ApiResponse.ok(
                MessageConstants.MSG_CREDENTIAL_VALIDATED_OK,
                rechargeWorkflowService.validateCredential(req)
        );
    }

    /**
     * 步骤 3：提交核销并启动异步代充流水线。
     */
    @PostMapping(ApiRouteConstants.PUBLIC_SUBMIT_RECHARGE)
    public ApiResponse<PortalDtos.TaskProgressResponse> submitRecharge(
            @Valid @RequestBody PortalDtos.SubmitRechargeRequest req
    ) {
        return ApiResponse.ok(rechargeWorkflowService.submitRecharge(req));
    }

    /**
     * 实时轮询查询指定任务单的执行阶段与进度详情。
     */
    @GetMapping(ApiRouteConstants.PUBLIC_TASK_DETAIL)
    public ApiResponse<PortalDtos.TaskProgressResponse> getTaskDetail(
            @PathVariable(ApiRouteConstants.PATH_VAR_TASK_NO) String taskNo
    ) {
        return ApiResponse.ok(rechargeWorkflowService.getPublicTaskProgress(taskNo));
    }
}
