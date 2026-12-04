package com.stanautocard.controller.admin;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.service.AdminAuthAndDashboardService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理后台身份认证、密码修改与仪表盘统计控制器。
 */
@RestController
@RequestMapping(ApiRouteConstants.ADMIN_BASE)
public class AdminAuthController {

    private final AdminAuthAndDashboardService authAndDashboardService;

    public AdminAuthController(AdminAuthAndDashboardService authAndDashboardService) {
        this.authAndDashboardService = authAndDashboardService;
    }

    /**
     * 管理员登录获取会话令牌。
     */
    @PostMapping(ApiRouteConstants.ADMIN_AUTH_LOGIN)
    public ApiResponse<AdminDtos.LoginResponse> login(@Valid @RequestBody AdminDtos.LoginRequest req) {
        return ApiResponse.ok(authAndDashboardService.login(req));
    }

    /**
     * 查询当前登录管理员账号与是否需强制修改初始密码。
     */
    @GetMapping(ApiRouteConstants.ADMIN_AUTH_ME)
    public ApiResponse<AdminDtos.AdminProfileResponse> currentProfile(HttpServletRequest request) {
        String username = (String) request.getAttribute(HttpHeaderConstants.ATTR_AUTHENTICATED_ADMIN);
        return ApiResponse.ok(authAndDashboardService.getProfile(username));
    }

    /**
     * 修改管理员登录密码并换发新令牌。
     */
    @PostMapping(ApiRouteConstants.ADMIN_AUTH_CHANGE_PASSWORD)
    public ApiResponse<AdminDtos.LoginResponse> changePassword(
            HttpServletRequest request,
            @Valid @RequestBody AdminDtos.ChangePasswordRequest req
    ) {
        String username = (String) request.getAttribute(HttpHeaderConstants.ATTR_AUTHENTICATED_ADMIN);
        return ApiResponse.ok(
                MessageConstants.MSG_PASSWORD_CHANGED,
                authAndDashboardService.changePassword(username, req)
        );
    }

    /**
     * 获取后台仪表盘核心运营指标汇总。
     */
    @GetMapping(ApiRouteConstants.ADMIN_DASHBOARD_SUMMARY)
    public ApiResponse<AdminDtos.DashboardSummaryResponse> getDashboardSummary() {
        return ApiResponse.ok(authAndDashboardService.getDashboardSummary());
    }
}
