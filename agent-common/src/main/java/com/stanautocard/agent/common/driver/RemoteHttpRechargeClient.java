package com.stanautocard.agent.common.driver;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.agent.common.model.AgentCallbackPayload;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.RechargeExecutionContext;
import com.stanautocard.agent.common.model.RechargeExecutionOutcome;
import com.stanautocard.constant.AgentSpiConstants;
import com.stanautocard.model.enums.AgentDriverMode;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 通用远程 HTTP 上游代充通道客户端。
 * 供各具体 Agent 模块在切换至 HTTP_REMOTE 驱动模式时复用标准 JSON 交互与回调解析协议。
 */
@Component
public class RemoteHttpRechargeClient {

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    /**
     * 构造通用远程 HTTP 客户端实例。
     *
     * @param objectMapper Spring 托管或默认 Jackson 序列化器
     */
    public RemoteHttpRechargeClient(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(AgentSpiConstants.DEFAULT_CONNECT_TIMEOUT_SECONDS))
                .build();
    }

    /**
     * 向配置的远程上游 API 发起标准 JSON 代充请求。
     *
     * @param agentCode 当前 Agent 模块编码
     * @param context   代充执行上下文
     * @return 代充执行结果（支持同步成功、异步等待回调或失败）
     */
    public RechargeExecutionOutcome invokeRemote(String agentCode, RechargeExecutionContext context) {
        AgentRuntimeConfig config = context.runtimeConfig();
        if (config == null || config.upstreamApiUrl() == null || config.upstreamApiUrl().isBlank()) {
            return RechargeExecutionOutcome.failed(AgentSpiConstants.MSG_MISSING_UPSTREAM_URL);
        }

        int timeoutSec = config.timeoutSeconds() > 0
                ? config.timeoutSeconds()
                : AgentSpiConstants.DEFAULT_REQUEST_TIMEOUT_SECONDS;

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put(AgentSpiConstants.FIELD_TASK_NO, context.taskNo());
            payload.put(AgentSpiConstants.FIELD_AGENT_CODE, agentCode);
            payload.put(AgentSpiConstants.FIELD_TIER_CODE, context.tierCode());
            payload.put(AgentSpiConstants.FIELD_PLAN_NAME, context.planName());
            payload.put(AgentSpiConstants.FIELD_CREDENTIALS, context.credentials());

            String requestBody = objectMapper.writeValueAsString(payload);
            HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                    .uri(URI.create(config.upstreamApiUrl().trim()))
                    .timeout(Duration.ofSeconds(timeoutSec))
                    .header(AgentSpiConstants.HEADER_CONTENT_TYPE, AgentSpiConstants.CONTENT_TYPE_JSON)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8));

            if (config.upstreamApiKey() != null && !config.upstreamApiKey().isBlank()) {
                reqBuilder.header(
                        AgentSpiConstants.HEADER_AUTHORIZATION,
                        AgentSpiConstants.BEARER_PREFIX + config.upstreamApiKey().trim()
                );
            }

            HttpResponse<String> response = httpClient.send(
                    reqBuilder.build(),
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
            );

            int statusCode = response.statusCode();
            if (statusCode < AgentSpiConstants.HTTP_OK_MIN || statusCode >= AgentSpiConstants.HTTP_OK_MAX_EXCLUSIVE) {
                return RechargeExecutionOutcome.failed(
                        String.format(AgentSpiConstants.MSG_REMOTE_HTTP_ERROR, statusCode, response.body())
                );
            }

            JsonNode root = objectMapper.readTree(response.body());
            String statusText = root.path(AgentSpiConstants.FIELD_STATUS).asText("");
            String upstreamOrderId = root.path(AgentSpiConstants.FIELD_UPSTREAM_ORDER_ID).asText(null);
            String message = root.path(AgentSpiConstants.FIELD_MESSAGE).asText("");

            if (AgentSpiConstants.REMOTE_STATUS_PROCESSING.equalsIgnoreCase(statusText)) {
                return RechargeExecutionOutcome.waitingCallback(upstreamOrderId, message);
            }
            boolean successFlag = root.path(AgentSpiConstants.FIELD_SUCCESS).asBoolean(false)
                    || AgentSpiConstants.REMOTE_STATUS_SUCCESS.equalsIgnoreCase(statusText);
            if (successFlag) {
                return RechargeExecutionOutcome.succeeded(upstreamOrderId, message);
            }
            return RechargeExecutionOutcome.failed(message);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return RechargeExecutionOutcome.failed(
                    String.format(AgentSpiConstants.MSG_REMOTE_NETWORK_ERROR, ie.getMessage())
            );
        } catch (Exception ex) {
            return RechargeExecutionOutcome.failed(
                    String.format(AgentSpiConstants.MSG_REMOTE_NETWORK_ERROR, ex.getMessage())
            );
        }
    }

    /**
     * 解析标准上游异步 Webhook 回调 JSON。
     *
     * @param rawJsonBody 原始请求体字符串
     * @return 标准化回调结果
     */
    public AgentCallbackPayload parseStandardCallback(String rawJsonBody) {
        try {
            JsonNode root = objectMapper.readTree(rawJsonBody);
            String taskNo = root.path(AgentSpiConstants.FIELD_TASK_NO).asText("").trim();
            if (taskNo.isEmpty()) {
                throw new AgentExecutionException(AgentSpiConstants.FIELD_TASK_NO);
            }
            String statusText = root.path(AgentSpiConstants.FIELD_STATUS).asText("");
            boolean success = root.path(AgentSpiConstants.FIELD_SUCCESS).asBoolean(false)
                    || AgentSpiConstants.REMOTE_STATUS_SUCCESS.equalsIgnoreCase(statusText);
            String upstreamOrderId = root.path(AgentSpiConstants.FIELD_UPSTREAM_ORDER_ID).asText(null);
            String message = root.path(AgentSpiConstants.FIELD_MESSAGE).asText("");
            return new AgentCallbackPayload(taskNo, success, upstreamOrderId, message);
        } catch (AgentExecutionException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AgentExecutionException(ex.getMessage(), ex);
        }
    }

    /**
     * 执行通用驱动配置健康状态检查。
     *
     * @param agentCode     模块编码
     * @param runtimeConfig 当前运行时配置快照
     * @return 健康检查报告
     */
    public AgentHealthStatus evaluateConfigHealth(String agentCode, AgentRuntimeConfig runtimeConfig) {
        AgentDriverMode mode = runtimeConfig != null && runtimeConfig.driverMode() != null
                ? runtimeConfig.driverMode()
                : AgentDriverMode.SANDBOX;
        if (mode == AgentDriverMode.SANDBOX) {
            return new AgentHealthStatus(agentCode, true, mode, AgentSpiConstants.MSG_HEALTH_SANDBOX_OK);
        }
        if (runtimeConfig.upstreamApiUrl() == null || runtimeConfig.upstreamApiUrl().isBlank()) {
            return new AgentHealthStatus(agentCode, false, mode, AgentSpiConstants.MSG_MISSING_UPSTREAM_URL);
        }
        return new AgentHealthStatus(agentCode, true, mode, AgentSpiConstants.MSG_HEALTH_REMOTE_OK);
    }
}
