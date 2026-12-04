package com.stanautocard.agent.common.spi;

import com.stanautocard.agent.common.model.AgentCallbackPayload;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.RechargeExecutionContext;
import com.stanautocard.agent.common.model.RechargeExecutionOutcome;

import java.util.Map;

/**
 * 代充流程 Agent 统一抽象接口（SPI）。
 * 每个独立代充业务模块（如 gemini-agent、gpt-agent）均须实现该接口，
 * 由主服务通过 RechargeAgentManager 统一发现、管理与调度，实现职责彻底分离。
 */
public interface RechargeAgent {

    /**
     * 获取当前代充模块的静态能力描述与动态表单定义。
     *
     * @return 模块描述符
     */
    AgentDescriptor descriptor();

    /**
     * 在步骤二与提交核销前校验用户填写的目标账号凭据合法性。
     * 若不合法，直接抛出 {@link com.stanautocard.agent.common.exception.AgentExecutionException}。
     *
     * @param credentials 用户提交的凭据键值映射
     */
    void validateCredentials(Map<String, String> credentials);

    /**
     * 对用户提交的敏感凭据生成安全脱敏摘要（仅用于后台任务单核对与审计，严禁留存完整令牌）。
     *
     * @param credentials 用户提交的凭据键值映射
     * @return 脱敏后的摘要文本
     */
    String maskCredentials(Map<String, String> credentials);

    /**
     * 执行完整代充业务流水线（支持沙箱模拟驱动或远程 HTTP 上游驱动）。
     *
     * @param context 单次代充任务执行上下文
     * @return 代充执行结果
     */
    RechargeExecutionOutcome executeRecharge(RechargeExecutionContext context);

    /**
     * 解析来自外部上游通道的异步 Webhook 回调请求体。
     *
     * @param rawJsonBody 原始 JSON 请求体
     * @return 标准回调结果载荷
     */
    AgentCallbackPayload parseCallback(String rawJsonBody);

    /**
     * 根据当前运行时配置执行模块健康自检。
     *
     * @param runtimeConfig 当前通道配置快照
     * @return 健康自检报告
     */
    AgentHealthStatus checkHealth(AgentRuntimeConfig runtimeConfig);
}
