package com.stanautocard.agent.common.registry;

import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.agent.common.model.AgentCallbackPayload;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.RechargeExecutionContext;
import com.stanautocard.agent.common.model.RechargeExecutionOutcome;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.model.enums.AgentDriverMode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * agent-common 模块统一注册管理中心单元测试。
 */
class DefaultRechargeAgentManagerTest {

    @Test
    void shouldSortAndLookupRegisteredAgentsByCode() {
        RechargeAgent second = stubAgent("gpt", "GPT 代充", 20);
        RechargeAgent first = stubAgent("gemini", "Gemini 代充", 10);

        DefaultRechargeAgentManager manager = new DefaultRechargeAgentManager(List.of(second, first));

        assertEquals(2, manager.listAllAgents().size());
        assertEquals("gemini", manager.listAllAgents().get(0).descriptor().agentCode());
        assertTrue(manager.isRegistered("GEMINI"));
        assertEquals("GPT 代充", manager.getRequiredAgent("gpt").descriptor().agentName());
        assertThrows(AgentExecutionException.class, () -> manager.getRequiredAgent("unknown"));
    }

    private RechargeAgent stubAgent(String code, String name, int order) {
        AgentDescriptor desc = new AgentDescriptor(
                code, name, name, name, order, "1m", "", "", "", List.of(), List.of()
        );
        return new RechargeAgent() {
            @Override
            public AgentDescriptor descriptor() {
                return desc;
            }

            @Override
            public void validateCredentials(Map<String, String> credentials) {
            }

            @Override
            public String maskCredentials(Map<String, String> credentials) {
                return "****";
            }

            @Override
            public RechargeExecutionOutcome executeRecharge(RechargeExecutionContext context) {
                return RechargeExecutionOutcome.succeeded("OK-1", "ok");
            }

            @Override
            public AgentCallbackPayload parseCallback(String rawJsonBody) {
                return new AgentCallbackPayload("T1", true, "OK-1", "ok");
            }

            @Override
            public AgentHealthStatus checkHealth(AgentRuntimeConfig runtimeConfig) {
                return new AgentHealthStatus(code, true, AgentDriverMode.SANDBOX, "ok");
            }
        };
    }
}
