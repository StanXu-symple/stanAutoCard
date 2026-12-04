package com.stanautocard.security;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.entity.AdminAccount;
import com.stanautocard.repository.AdminAccountRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 管理后台身份认证与首次登录强制改密安全拦截器。
 */
@Component
public class AdminAuthInterceptor implements HandlerInterceptor {

    private final AdminTokenService tokenService;
    private final AdminAccountRepository adminAccountRepository;

    public AdminAuthInterceptor(AdminTokenService tokenService, AdminAccountRepository adminAccountRepository) {
        this.tokenService = tokenService;
        this.adminAccountRepository = adminAccountRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (HttpMethod.OPTIONS.matches(request.getMethod())) {
            return true;
        }
        String uri = request.getRequestURI();
        if (ApiRouteConstants.ADMIN_AUTH_LOGIN_FULL.equals(uri)) {
            return true;
        }

        String authHeader = request.getHeader(HttpHeaderConstants.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(HttpHeaderConstants.BEARER_PREFIX)) {
            throw new BusinessException(HttpHeaderConstants.CODE_UNAUTHORIZED, MessageConstants.ERR_ADMIN_UNAUTHORIZED);
        }
        String rawToken = authHeader.substring(HttpHeaderConstants.BEARER_PREFIX.length()).trim();

        AdminTokenService.VerifiedTokenClaims claims = tokenService.verifyToken(rawToken)
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_UNAUTHORIZED,
                        MessageConstants.ERR_ADMIN_UNAUTHORIZED
                ));

        AdminAccount account = adminAccountRepository.findByUsername(claims.username())
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_UNAUTHORIZED,
                        MessageConstants.ERR_ADMIN_UNAUTHORIZED
                ));

        if (!account.getTokenVersion().equals(claims.tokenVersion())) {
            throw new BusinessException(HttpHeaderConstants.CODE_UNAUTHORIZED, MessageConstants.ERR_ADMIN_UNAUTHORIZED);
        }

        // 若仍处于初始密码未修改状态，仅放行查询当前账户与修改密码两个接口，阻断其余所有后台接口
        if (account.isMustChangePassword()
                && !ApiRouteConstants.ADMIN_AUTH_CHANGE_PASSWORD_FULL.equals(uri)
                && !ApiRouteConstants.ADMIN_AUTH_ME_FULL.equals(uri)) {
            throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_MUST_CHANGE_INITIAL_PWD);
        }

        request.setAttribute(HttpHeaderConstants.ATTR_AUTHENTICATED_ADMIN, account.getUsername());
        return true;
    }
}
