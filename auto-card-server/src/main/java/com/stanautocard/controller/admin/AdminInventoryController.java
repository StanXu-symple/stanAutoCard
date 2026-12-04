package com.stanautocard.controller.admin;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.model.dto.PageResult;
import com.stanautocard.model.enums.CardKeyStatus;
import com.stanautocard.model.enums.RechargeTaskStatus;
import com.stanautocard.service.CardKeyService;
import com.stanautocard.service.PortalSettingService;
import com.stanautocard.service.RechargeWorkflowService;
import com.stanautocard.util.TimeFormatUtils;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理后台套餐档位、卡密仓库生成/导入/导出与代充任务审计控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.ADMIN_BASE)
public class AdminInventoryController {

    private final PortalSettingService portalSettingService;
    private final CardKeyService cardKeyService;
    private final RechargeWorkflowService rechargeWorkflowService;

    public AdminInventoryController(
            PortalSettingService portalSettingService,
            CardKeyService cardKeyService,
            RechargeWorkflowService rechargeWorkflowService
    ) {
        this.portalSettingService = portalSettingService;
        this.cardKeyService = cardKeyService;
        this.rechargeWorkflowService = rechargeWorkflowService;
    }

    // ==================== 套餐档位管理 ====================

    @GetMapping(ApiRouteConstants.ADMIN_PLANS)
    public ApiResponse<List<AdminDtos.AdminPlanView>> listPlans() {
        return ApiResponse.ok(portalSettingService.listAdminPlans());
    }

    @PostMapping(ApiRouteConstants.ADMIN_PLANS)
    public ApiResponse<AdminDtos.AdminPlanView> createPlan(@Valid @RequestBody AdminDtos.SavePlanRequest req) {
        return ApiResponse.ok(portalSettingService.createPlan(req));
    }

    @PutMapping(ApiRouteConstants.ADMIN_PLAN_BY_ID)
    public ApiResponse<AdminDtos.AdminPlanView> updatePlan(
            @PathVariable(ApiRouteConstants.PATH_VAR_ID) Long id,
            @Valid @RequestBody AdminDtos.SavePlanRequest req
    ) {
        return ApiResponse.ok(portalSettingService.updatePlan(id, req));
    }

    @DeleteMapping(ApiRouteConstants.ADMIN_PLAN_BY_ID)
    public ApiResponse<Void> deletePlan(@PathVariable(ApiRouteConstants.PATH_VAR_ID) Long id) {
        portalSettingService.deletePlan(id);
        return ApiResponse.ok(null);
    }

    // ==================== 卡密库存管理 ====================

    @GetMapping(ApiRouteConstants.ADMIN_CARDS)
    public ApiResponse<PageResult<AdminDtos.AdminCardView>> queryCards(
            @RequestParam(required = false) String agentCode,
            @RequestParam(required = false) Long planId,
            @RequestParam(required = false) CardKeyStatus status,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = size <= 0 ? CardTaskConstants.DEFAULT_PAGE_SIZE : size;
        return ApiResponse.ok(cardKeyService.queryAdminCards(agentCode, planId, status, batchNo, keyword, page, safeSize));
    }

    @PostMapping(ApiRouteConstants.ADMIN_CARDS_GENERATE)
    public ApiResponse<AdminDtos.BatchCardsResultResponse> generateCards(
            @Valid @RequestBody AdminDtos.GenerateCardsRequest req
    ) {
        return ApiResponse.ok(cardKeyService.generateCards(req));
    }

    @PostMapping(ApiRouteConstants.ADMIN_CARDS_IMPORT)
    public ApiResponse<AdminDtos.BatchCardsResultResponse> importCards(
            @Valid @RequestBody AdminDtos.ImportCardsRequest req
    ) {
        return ApiResponse.ok(cardKeyService.importCards(req));
    }

    @GetMapping(ApiRouteConstants.ADMIN_CARDS_EXPORT)
    public ResponseEntity<String> exportCards(
            @RequestParam(required = false) String agentCode,
            @RequestParam(required = false) Long planId,
            @RequestParam(required = false) CardKeyStatus status,
            @RequestParam(required = false) String batchNo,
            @RequestParam(required = false) String keyword
    ) {
        String content = cardKeyService.exportCardCodesPlainText(agentCode, planId, status, batchNo, keyword);
        String disposition = String.format(HttpHeaderConstants.EXPORT_ATTACHMENT_TEMPLATE, TimeFormatUtils.nowCompact());
        return ResponseEntity.ok()
                .header(HttpHeaderConstants.CONTENT_DISPOSITION, disposition)
                .header(org.springframework.http.HttpHeaders.CONTENT_TYPE, HttpHeaderConstants.TEXT_PLAIN_UTF8)
                .body(content);
    }

    @PatchMapping(ApiRouteConstants.ADMIN_CARD_STATUS)
    public ApiResponse<AdminDtos.AdminCardView> updateCardStatus(
            @PathVariable(ApiRouteConstants.PATH_VAR_ID) Long id,
            @Valid @RequestBody AdminDtos.UpdateCardStatusRequest req
    ) {
        return ApiResponse.ok(cardKeyService.updateCardStatus(id, req.status()));
    }

    @DeleteMapping(ApiRouteConstants.ADMIN_CARD_BY_ID)
    public ApiResponse<Void> deleteCard(@PathVariable(ApiRouteConstants.PATH_VAR_ID) Long id) {
        cardKeyService.deleteCard(id);
        return ApiResponse.ok(null);
    }

    // ==================== 代充任务审计 ====================

    @GetMapping(ApiRouteConstants.ADMIN_TASKS)
    public ApiResponse<PageResult<AdminDtos.AdminTaskView>> queryTasks(
            @RequestParam(required = false) String agentCode,
            @RequestParam(required = false) RechargeTaskStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        int safeSize = size <= 0 ? CardTaskConstants.DEFAULT_PAGE_SIZE : size;
        return ApiResponse.ok(rechargeWorkflowService.queryAdminTasks(agentCode, status, keyword, page, safeSize));
    }

    @PostMapping(ApiRouteConstants.ADMIN_TASK_RESET)
    public ApiResponse<AdminDtos.AdminTaskView> resetTaskCard(@PathVariable(ApiRouteConstants.PATH_VAR_ID) Long id) {
        return ApiResponse.ok(rechargeWorkflowService.resetTaskAndUnlockCard(id));
    }
}
