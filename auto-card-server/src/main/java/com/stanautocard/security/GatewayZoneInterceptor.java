package com.stanautocard.security;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.ConfigKeyConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.enums.GatewayZone;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 双端口双向物理隔离纵深防御拦截器。
 * - PUBLIC 端口区域：仅允许访问 /api/public/** 与 /api/health，严禁访问 /api/admin/** 与 /api/callback/**；
 * - ADMIN 端口区域：仅允许访问 /api/admin/**、/api/callback/** 与 /api/health，严禁访问 /api/public/**。
 */
@Component
public class GatewayZoneInterceptor implements HandlerInterceptor {

    private final boolean enforceGatewayZone;

    public GatewayZoneInterceptor(@Value(ConfigKeyConstants.PROP_ENFORCE_GATEWAY_ZONE) boolean enforceGatewayZone) {
        this.enforceGatewayZone = enforceGatewayZone;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String uri = request.getRequestURI();
        String zoneHeader = request.getHeader(HttpHeaderConstants.GATEWAY_ZONE_HEADER);

        boolean adminOrCallbackEndpoint = uri.startsWith(ApiRouteConstants.ADMIN_BASE)
                || uri.startsWith(ApiRouteConstants.CALLBACK_BASE);
        if (adminOrCallbackEndpoint) {
            if (GatewayZone.PUBLIC.name().equalsIgnoreCase(zoneHeader)) {
                throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_GATEWAY_ZONE_DENIED);
            }
            if (enforceGatewayZone && !GatewayZone.ADMIN.name().equalsIgnoreCase(zoneHeader)) {
                throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_GATEWAY_ZONE_DENIED);
            }
            return true;
        }

        if (uri.startsWith(ApiRouteConstants.PUBLIC_BASE)) {
            if (GatewayZone.ADMIN.name().equalsIgnoreCase(zoneHeader)) {
                throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_ADMIN_ZONE_PUBLIC_API_DENIED);
            }
            if (enforceGatewayZone && !GatewayZone.PUBLIC.name().equalsIgnoreCase(zoneHeader)) {
                throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_ADMIN_ZONE_PUBLIC_API_DENIED);
            }
        }
        return true;
    }
}
