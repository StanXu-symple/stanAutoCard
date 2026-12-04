package com.stanautocard.agent.common.registry;

import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.spi.RechargeAgent;

import java.util.List;
import java.util.Optional;

/**
 * 代充流程 Agent 统一管理与注册表接口。
 * 同时管理代码内置模块（如 gemini-agent、gpt-agent）与管理后台动态创建的自定义代充类型。
 */
public interface RechargeAgentManager {

    /**
     * 获取按默认权重升序排列的全部代码内置代充 Agent 模块。
     *
     * @return 不可变内置 Agent 列表
     */
    List<RechargeAgent> listAllAgents();

    /**
     * 按模块唯一编码查找代码内置 Agent 实例。
     *
     * @param agentCode 模块编码（忽略大小写）
     * @return 可选内置 Agent 实例
     */
    Optional<RechargeAgent> findAgent(String agentCode);

    /**
     * 按模块唯一编码获取代码内置 Agent 实例，若未注册则抛出受控异常。
     *
     * @param agentCode 模块编码
     * @return Agent 实例
     */
    RechargeAgent getRequiredAgent(String agentCode);

    /**
     * 判断指定编码是否为代码内置的代充 Agent 模块。
     *
     * @param agentCode 模块编码
     * @return true 表示内置模块
     */
    boolean isRegistered(String agentCode);

    /**
     * 根据后台动态配置的业务描述符构建通用可执行代充 Agent 实例。
     *
     * @param customDescriptor 动态代充类型描述符
     * @return 可执行 RechargeAgent 实例
     */
    RechargeAgent createDynamicAgent(AgentDescriptor customDescriptor);
}
