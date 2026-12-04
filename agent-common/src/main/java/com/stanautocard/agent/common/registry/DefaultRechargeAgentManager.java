package com.stanautocard.agent.common.registry;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.driver.RemoteHttpRechargeClient;
import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.service.GenericConfigurableRechargeAgent;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.constant.AgentSpiConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
 * 自动纳管所有实现 {@link RechargeAgent} 的内置模块，并提供动态代充类型实例构建能力。
 */
@Component
public class DefaultRechargeAgentManager implements RechargeAgentManager {

    private static final Logger log = LoggerFactory.getLogger(DefaultRechargeAgentManager.class);

    private final List<RechargeAgent> orderedAgents;
    private final Map<String, RechargeAgent> agentMap;
    private final RemoteHttpRechargeClient remoteClient;

    /**
     * 供单元测试使用的便捷构造器。
     *
     * @param discoveredAgents 内置模块列表
     */
    public DefaultRechargeAgentManager(List<RechargeAgent> discoveredAgents) {
        this(discoveredAgents, new RemoteHttpRechargeClient(new ObjectMapper()));
    }

    /**
     * Spring 容器主注入构造器。
     *
     * @param discoveredAgents 自动发现的全部内置代充模块
     * @param remoteClient     通用远程 HTTP 客户端
     */
    @Autowired
    public DefaultRechargeAgentManager(
            List<RechargeAgent> discoveredAgents,
            RemoteHttpRechargeClient remoteClient
    ) {
        List<RechargeAgent> sorted = (discoveredAgents == null ? List.<RechargeAgent>of() : discoveredAgents)
                .stream()
                .sorted(Comparator.comparingInt(agent -> agent.descriptor().sortOrder()))
                .toList();

        Map<String, RechargeAgent> registry = new LinkedHashMap<>();
        for (RechargeAgent agent : sorted) {
            String normalizedCode = normalizeCode(agent.descriptor().agentCode());
            registry.put(normalizedCode, agent);
            log.info("已注册内置代充业务 Agent 模块: code={}, name={}", normalizedCode, agent.descriptor().agentName());
        }

        this.orderedAgents = Collections.unmodifiableList(sorted);
        this.agentMap = Collections.unmodifiableMap(registry);
        this.remoteClient = remoteClient;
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

    @Override
    public RechargeAgent createDynamicAgent(AgentDescriptor customDescriptor) {
        return new GenericConfigurableRechargeAgent(customDescriptor, remoteClient);
    }

    private String normalizeCode(String rawCode) {
        return rawCode.trim().toLowerCase(Locale.ROOT);
    }
}
