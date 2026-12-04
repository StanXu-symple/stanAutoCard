package com.stanautocard.model.enums;

/**
 * 代充 Agent 执行驱动模式枚举。
 * 定义各代充业务模块支持的底层通道执行方式。
 */
public enum AgentDriverMode {

    /**
     * 沙箱全链路模拟驱动：无需外部上游服务即可完整演练三步核销与阶段日志回传。
     */
    SANDBOX("沙箱模拟驱动"),

    /**
     * 通用远程 HTTP 上游 API 驱动：按标准 JSON 契约调用外部真实代充网关或中转服务。
     */
    HTTP_REMOTE("远程 HTTP 上游驱动");

    /**
     * 面向界面展示的中文名称。
     */
    private final String label;

    AgentDriverMode(String label) {
        this.label = label;
    }

    /**
     * 获取驱动模式中文展示名称。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
