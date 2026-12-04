package com.stanautocard.agent.common.registry;

import com.stanautocard.agent.common.spi.RechargeAgent;

import java.util.List;
import java.util.Optional;

/**
 * 代充流程 Agent 统一管理与注册表接口。
 * 向主服务提供模块发现、按编码路由与全量能力枚举能力。
 */
public interface RechargeAgentManager {

    /**
     * 获取按默认权重升序排列的全部已注册代充 Agent 模块。
     *
     * @return 不可变 Agent 列表
     */
    List<RechargeAgent> listAllAgents();

    /**
     * 按模块唯一编码查找对应的 Agent 实例。
     *
     * @param agentCode 模块编码（忽略大小写）
     * @return 可选 Agent 实例
     */
    Optional<RechargeAgent> findAgent(String agentCode);

    /**
     * 按模块唯一编码获取 Agent 实例，若未注册则抛出受控异常。
     *
     * @param agentCode 模块编码
     * @return Agent 实例
     */
    RechargeAgent getRequiredAgent(String agentCode);

    /**
     * 判断指定编码的代充 Agent 模块是否已挂载注册。
     *
     * @param agentCode 模块编码
     * @return true 表示已注册
     */
    boolean isRegistered(String agentCode);
}
