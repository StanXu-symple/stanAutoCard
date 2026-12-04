package com.stanautocard.agent.common.registry;

import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.constant.AgentSpiConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * 代充流程 Agent 默认统一注册管理中心实现。
 * 启动阶段自动收集所有实现 {@link RechargeAgent} 的业务模块 Bean，无需硬编码模块清单。
 */
@Component
public class DefaultRechargeAgentManager implements RechargeAgentManager {

    private static final Logger log = LoggerFactory.getLogger(DefaultRechargeAgentManager.class);

    private final List<RechargeAgent> orderedAgents;
    private final Map<String, RechargeAgent> agentMap;

    /**
     * 自动装配所有已引入依赖的 RechargeAgent 实现模块。
     *
     * @param discoveredAgents Spring 容器自动注入的全部代充模块实例列表
     */
    public DefaultRechargeAgentManager(List<RechargeAgent> discoveredAgents) {
        List<RechargeAgent> sorted = (discoveredAgents == null ? List.<RechargeAgent>of() : discoveredAgents)
                .stream()
                .sorted(Comparator.comparingInt(agent -> agent.descriptor().sortOrder()))
                .toList();

        Map<String, RechargeAgent> registry = new LinkedHashMap<>();
        for (RechargeAgent agent : sorted) {
            String normalizedCode = normalizeCode(agent.descriptor().agentCode());
            registry.put(normalizedCode, agent);
            log.info("已注册代充业务 Agent 模块: code={}, name={}", normalizedCode, agent.descriptor().agentName());
        }

        this.orderedAgents = Collections.unmodifiableList(sorted);
        this.agentMap = Collections.unmodifiableMap(registry);
    }

    @Override
    public List<RechargeAgent> listAllAgents() {
        return orderedAgents;
    }

    @Override
    public Optional<RechargeAgent> findAgent(String agentCode) {
        if (agentCode == null || agentCode.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(agentMap.get(normalizeCode(agentCode)));
    }

    @Override
    public RechargeAgent getRequiredAgent(String agentCode) {
        return findAgent(agentCode).orElseThrow(
                () -> new AgentExecutionException(String.format(AgentSpiConstants.MSG_AGENT_NOT_REGISTERED, agentCode))
        );
    }

    @Override
    public boolean isRegistered(String agentCode) {
        return findAgent(agentCode).isPresent();
    }

    /**
     * 规范化模块编码（去空白并统一转小写）。
     */
    private String normalizeCode(String rawCode) {
        return rawCode.trim().toLowerCase(Locale.ROOT);
    }
}
