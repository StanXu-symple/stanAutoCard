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
 * 双端口物理隔离纵深防御拦截器。
 * 当请求显式携带 PUBLIC 区域头，或在容器强制隔离模式下未携带 ADMIN 区域头时，
 * 严禁访问 /api/admin/** 与 /api/callback/** 接口。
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
        boolean restrictedEndpoint = uri.startsWith(ApiRouteConstants.ADMIN_BASE)
                || uri.startsWith(ApiRouteConstants.CALLBACK_BASE);
        if (!restrictedEndpoint) {
            return true;
        }

        String zoneHeader = request.getHeader(HttpHeaderConstants.GATEWAY_ZONE_HEADER);
        if (GatewayZone.PUBLIC.name().equalsIgnoreCase(zoneHeader)) {
            throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_GATEWAY_ZONE_DENIED);
        }
        if (enforceGatewayZone && !GatewayZone.ADMIN.name().equalsIgnoreCase(zoneHeader)) {
            throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_GATEWAY_ZONE_DENIED);
        }
        return true;
    }
}
