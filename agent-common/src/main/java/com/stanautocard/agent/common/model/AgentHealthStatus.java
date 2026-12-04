package com.stanautocard.agent.common.model;

import com.stanautocard.model.enums.AgentDriverMode;

/**
 * 代充 Agent 模块健康自检报告。
 *
 * @param agentCode  模块唯一编码
 * @param healthy    是否处于可正常提供服务状态
 * @param driverMode 当前生效驱动模式
 * @param detail     健康状态详细说明
 */
public record AgentHealthStatus(
        String agentCode,
        boolean healthy,
        AgentDriverMode driverMode,
        String detail
) {
}
