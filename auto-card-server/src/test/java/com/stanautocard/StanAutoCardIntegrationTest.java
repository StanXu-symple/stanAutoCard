package com.stanautocard;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.constant.AgentSpiConstants;
import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.GeminiAgentConstants;
import com.stanautocard.constant.GptAgentConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.GatewayZone;
import com.stanautocard.model.enums.PlanStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * StanAutoCard 全链路集成测试：
 * 验证多模块 Agent 注册发现、首次登录强制改密、双端口区域隔离、卡密生成、三步核销成功与失败防吞卡机制。
 */
@SpringBootTest
@AutoConfigureMockMvc
class StanAutoCardIntegrationTest {

    @TempDir
    static Path tempDir;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        String dbFile = tempDir.resolve("test_stan_autocard.db").toAbsolutePath().toString();
        registry.add("spring.datasource.url", () -> "jdbc:sqlite:" + dbFile + "?journal_mode=WAL&busy_timeout=5000");
        registry.add("stan.security.admin-username", () -> "admin");
        registry.add("stan.security.admin-password", () -> "InitialPass_2026_Safe!");
        registry.add("stan.security.enforce-gateway-zone", () -> "true");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPortalAndAdminAndAgentWorkflowShouldSucceed() throws Exception {
        // 1. 验证门户公开接口在 PUBLIC 区域可正常读取，且自动发现 gemini 与 gpt 两个独立 Agent 模块
        MvcResult portalRes = mockMvc.perform(get(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_PORTAL_OVERVIEW)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andReturn();
        JsonNode portalData = objectMapper.readTree(portalRes.getResponse().getContentAsString()).path("data");
        assertEquals(2, portalData.path("agents").size());
        assertEquals(GeminiAgentConstants.AGENT_CODE, portalData.path("agents").get(0).path("agentCode").asText());
        assertEquals(GptAgentConstants.AGENT_CODE, portalData.path("agents").get(1).path("agentCode").asText());

        // 2. 验证双端口双向区域隔离：PUBLIC 严禁访问 /api/admin/**，同时 ADMIN 严禁访问 /api/public/**
        mockMvc.perform(get(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_DASHBOARD_SUMMARY)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_PORTAL_OVERVIEW)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name()))
                .andExpect(status().isForbidden());

        // 3. 管理员在 ADMIN 区域使用初始密码登录，验证首次登录强制改密拦截生效
        String loginJson = objectMapper.writeValueAsString(new AdminDtos.LoginRequest("admin", "InitialPass_2026_Safe!"));
        MvcResult loginRes = mockMvc.perform(post(ApiRouteConstants.ADMIN_AUTH_LOGIN_FULL)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mustChangePassword").value(true))
                .andReturn();
        String initialToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // 未修改初始密码前访问业务接口必须被 403 拦截
        mockMvc.perform(get(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_PLANS)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + initialToken))
                .andExpect(status().isForbidden());

        // 执行修改密码（12位以上高强度新密码），换取正式令牌且旧令牌自动失效
        String changePwdJson = objectMapper.writeValueAsString(
                new AdminDtos.ChangePasswordRequest("InitialPass_2026_Safe!", "UpdatedAdmin_998877!")
        );
        MvcResult changedRes = mockMvc.perform(post(ApiRouteConstants.ADMIN_AUTH_CHANGE_PASSWORD_FULL)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + initialToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changePwdJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mustChangePassword").value(false))
                .andReturn();
        String activeToken = objectMapper.readTree(changedRes.getResponse().getContentAsString())
                .path("data").path("token").asText();

        // 将 gemini-agent 沙箱延迟调为 10ms 以加速集成测试执行
        String fastSandboxCfg = objectMapper.writeValueAsString(new AdminDtos.UpdateAgentConfigRequest(
                null, "/recharge/gemini", null, null,
                true, AgentDriverMode.SANDBOX, null, "secret-upstream-key", false,
                "cb-secret-123", false, null, null, null, null, null, null, 30, 10L, 10
        ));
        mockMvc.perform(put(ApiRouteConstants.ADMIN_BASE + "/agents/gemini/config")
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fastSandboxCfg))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.apiKeyConfigured").value(true));

        // 4. 查询种子套餐并批量生成 2 张 Gemini Pro 卡密
        MvcResult plansRes = mockMvc.perform(get(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_PLANS)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken))
                .andExpect(status().isOk())
                .andReturn();
        Long geminiPlanId = objectMapper.readTree(plansRes.getResponse().getContentAsString())
                .path("data").get(0).path("id").asLong();

        String genReq = objectMapper.writeValueAsString(new AdminDtos.GenerateCardsRequest(geminiPlanId, 2, "GMN", "测试批次"));
        MvcResult genRes = mockMvc.perform(post(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_CARDS_GENERATE)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(genReq))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdCount").value(2))
                .andReturn();
        JsonNode codesNode = objectMapper.readTree(genRes.getResponse().getContentAsString())
                .path("data").path("generatedCodes");
        String cardOne = codesNode.get(0).asText();
        String cardTwo = codesNode.get(1).asText();

        // 5. 前台三步流程测试：先测试 MOCK_FAIL 失败防吞卡，再用同一张卡密修正凭据重新充值成功！
        String verifyJson = objectMapper.writeValueAsString(new PortalDtos.VerifyCardRequest(cardOne, GeminiAgentConstants.AGENT_CODE));
        mockMvc.perform(post(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_VERIFY_CARD)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(verifyJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.redeemable").value(true));

        // 提交带 MOCK_FAIL 的凭据触发模拟失败
        String failSubmitJson = objectMapper.writeValueAsString(new PortalDtos.SubmitRechargeRequest(
                cardOne,
                GeminiAgentConstants.AGENT_CODE,
                Map.of(GeminiAgentConstants.FIELD_ACCESS_TOKEN, "GOOGLE_TOKEN_MOCK_FAIL_1234567890")
        ));
        MvcResult failTaskRes = mockMvc.perform(post(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_SUBMIT_RECHARGE)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(failSubmitJson))
                .andExpect(status().isOk())
                .andReturn();
        String failTaskNo = objectMapper.readTree(failTaskRes.getResponse().getContentAsString())
                .path("data").path("taskNo").asText();

        JsonNode polledFailTask = pollUntilFinished(failTaskNo);
        assertEquals("FAILED", polledFailTask.path("status").asText());
        assertTrue(polledFailTask.path("cardSafeToRetry").asBoolean());

        // 使用同一张卡密提交有效凭据重试，验证不吞卡且成功流转为 USED
        String okSubmitJson = objectMapper.writeValueAsString(new PortalDtos.SubmitRechargeRequest(
                cardOne,
                GeminiAgentConstants.AGENT_CODE,
                Map.of(
                        GeminiAgentConstants.FIELD_ACCESS_TOKEN, "GOOGLE_VALID_AUTH_TOKEN_ABCDEFGHIJKLMN",
                        GeminiAgentConstants.FIELD_ACCOUNT_EMAIL, "buyer@gmail.com"
                )
        ));
        MvcResult okTaskRes = mockMvc.perform(post(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_SUBMIT_RECHARGE)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(okSubmitJson))
                .andExpect(status().isOk())
                .andReturn();
        String okTaskNo = objectMapper.readTree(okTaskRes.getResponse().getContentAsString())
                .path("data").path("taskNo").asText();

        JsonNode polledOkTask = pollUntilFinished(okTaskNo);
        assertEquals("SUCCESS", polledOkTask.path("status").asText());
        assertEquals(100, polledOkTask.path("progressPercent").asInt());
        assertTrue(polledOkTask.path("upstreamOrderId").asText().startsWith(AgentSpiConstants.SANDBOX_RECEIPT_PREFIX));

        // 6. 验证批量查询卡密状态：cardOne 已核销完成，cardTwo 仍为待激活，不存在的卡密标记 exists=false
        String batchQueryJson = objectMapper.writeValueAsString(
                new PortalDtos.BatchQueryCardsRequest(List.of(cardOne, cardTwo, "GMN-NOT-EXIST-0000"))
        );
        MvcResult batchRes = mockMvc.perform(post(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_BATCH_QUERY_CARDS)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchQueryJson))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode batchItems = objectMapper.readTree(batchRes.getResponse().getContentAsString()).path("data");
        assertEquals("USED", batchItems.get(0).path("status").asText());
        assertEquals("UNUSED", batchItems.get(1).path("status").asText());
        assertFalse(batchItems.get(2).path("exists").asBoolean());

        // 7. 验证一键关闭 GPT 代充入口与动态新增「Claude 代充」（自定义路由 /recharge/claude-vip）全链路核销
        mockMvc.perform(patch(ApiRouteConstants.ADMIN_BASE + "/agents/gpt/toggle")
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminDtos.ToggleAgentRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));

        String createClaudeJson = objectMapper.writeValueAsString(new AdminDtos.CreateAgentTypeRequest(
                "claude", "Claude 代充", "/recharge/claude-vip", "ANTHROPIC · CLAUDE",
                "官方正版 Claude Pro / Max 自助代充", true, AgentDriverMode.SANDBOX,
                null, null, null, "https://claude.ai/", null, null, "2分钟",
                List.of("Claude Pro $20"), null, 30, 10L, 25
        ));
        mockMvc.perform(post(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_AGENTS)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createClaudeJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.routePath").value("/recharge/claude-vip"));

        // 校验门户仅暴露开启中的 gemini 与新增的 claude（gpt 已被关闭隐藏）
        MvcResult afterTogglePortal = mockMvc.perform(get(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_PORTAL_OVERVIEW)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode visibleAgents = objectMapper.readTree(afterTogglePortal.getResponse().getContentAsString())
                .path("data").path("agents");
        assertEquals(2, visibleAgents.size());
        assertEquals("gemini", visibleAgents.get(0).path("agentCode").asText());
        assertEquals("claude", visibleAgents.get(1).path("agentCode").asText());
        assertEquals("/recharge/claude-vip", visibleAgents.get(1).path("routePath").asText());

        // 通过自定义路由 /recharge/claude-vip 解析工作台，并为 claude 创建套餐、生成卡密完成三步代充
        mockMvc.perform(get(ApiRouteConstants.PUBLIC_BASE + "/agents/claude-vip")
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.agentCode").value("claude"));

        String createClaudePlan = objectMapper.writeValueAsString(new AdminDtos.SavePlanRequest(
                "claude", "Claude Pro 月度代充", "claude_pro_20", "¥149 / 月", "新品",
                "Claude 旗舰推理订阅", List.of("Claude 4 Sonnet/Opus"), null, PlanStatus.ACTIVE, 10
        ));
        MvcResult claudePlanRes = mockMvc.perform(post(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_PLANS)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createClaudePlan))
                .andExpect(status().isOk())
                .andReturn();
        Long claudePlanId = objectMapper.readTree(claudePlanRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        MvcResult claudeGenRes = mockMvc.perform(post(ApiRouteConstants.ADMIN_BASE + ApiRouteConstants.ADMIN_CARDS_GENERATE)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.ADMIN.name())
                        .header(HttpHeaderConstants.AUTHORIZATION, HttpHeaderConstants.BEARER_PREFIX + activeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AdminDtos.GenerateCardsRequest(claudePlanId, 1, "CLD", "Claude测试"))))
                .andExpect(status().isOk())
                .andReturn();
        String claudeCard = objectMapper.readTree(claudeGenRes.getResponse().getContentAsString())
                .path("data").path("generatedCodes").get(0).asText();

        MvcResult claudeSubmitRes = mockMvc.perform(post(ApiRouteConstants.PUBLIC_BASE + ApiRouteConstants.PUBLIC_SUBMIT_RECHARGE)
                        .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PortalDtos.SubmitRechargeRequest(
                                claudeCard, "claude", Map.of(AgentSpiConstants.DEFAULT_DYNAMIC_TOKEN_KEY, "CLAUDE_SESSION_TOKEN_1234567890")
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String claudeTaskNo = objectMapper.readTree(claudeSubmitRes.getResponse().getContentAsString())
                .path("data").path("taskNo").asText();
        assertEquals("SUCCESS", pollUntilFinished(claudeTaskNo).path("status").asText());
    }

    private JsonNode pollUntilFinished(String taskNo) throws Exception {
        for (int i = 0; i < 40; i++) {
            MvcResult res = mockMvc.perform(get(ApiRouteConstants.PUBLIC_BASE + "/recharge/tasks/" + taskNo)
                            .header(HttpHeaderConstants.GATEWAY_ZONE_HEADER, GatewayZone.PUBLIC.name()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode data = objectMapper.readTree(res.getResponse().getContentAsString()).path("data");
            String st = data.path("status").asText();
            if ("SUCCESS".equals(st) || "FAILED".equals(st)) {
                return data;
            }
            Thread.sleep(50L);
        }
        throw new AssertionError("等待代充异步任务完结超时: " + taskNo);
    }
}
