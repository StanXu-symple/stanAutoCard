package com.stanautocard.model.enums;

/**
 * 单容器双端口物理隔离网关区域枚举。
 * 由前置双端口 Nginx 注入受信任区域头，配合后端拦截器实现纵深隔离。
 */
public enum GatewayZone {

    /**
     * 公共门户与自助代充端口区域（严禁访问管理后台与上游回调接口）。
     */
    PUBLIC("公共门户区域"),

    /**
     * 管理后台与上游异步回调端口区域（开放全部管理与回调能力）。
     */
    ADMIN("管理与回调区域");

    /**
     * 区域中文说明标签。
     */
    private final String label;

    GatewayZone(String label) {
        this.label = label;
    }

    /**
     * 获取区域中文说明标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
