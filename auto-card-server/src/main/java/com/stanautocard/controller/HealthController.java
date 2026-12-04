package com.stanautocard.controller;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.model.dto.ApiResponse;
import com.stanautocard.util.TimeFormatUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 容器存活与就绪健康探针控制器。
 */
@RestController
public class HealthController {

    /**
     * 返回服务运行存活状态。
     */
    @GetMapping(ApiRouteConstants.HEALTH)
    public ApiResponse<Map<String, String>> health() {
        return ApiResponse.ok(Map.of(
                HttpHeaderConstants.HEALTH_KEY_STATUS, HttpHeaderConstants.HEALTH_STATUS_UP,
                HttpHeaderConstants.HEALTH_KEY_TIMESTAMP, TimeFormatUtils.nowStandard()
        ));
    }
}
