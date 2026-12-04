package com.stanautocard.agent.gpt.service;

import com.stanautocard.agent.common.driver.RemoteHttpRechargeClient;
import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.agent.common.model.AgentCallbackPayload;
import com.stanautocard.agent.common.model.AgentDescriptor;
import com.stanautocard.agent.common.model.AgentHealthStatus;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.CredentialFieldSpec;
import com.stanautocard.agent.common.model.RechargeExecutionContext;
import com.stanautocard.agent.common.model.RechargeExecutionOutcome;
import com.stanautocard.agent.common.model.RechargeStepUpdate;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.agent.common.util.CredentialMaskUtils;
import com.stanautocard.constant.AgentSpiConstants;
import com.stanautocard.constant.AgentStepConstants;
import com.stanautocard.constant.GptAgentConstants;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.AgentStageStatus;
import com.stanautocard.model.enums.CredentialFieldType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * OpenAI ChatGPT Plus / Pro 代充扩展样板实现模块。
 * 独立归属 gpt-agent 子工程，展示如何基于 agent-common 零侵入接入新代充产品线。
 */
@Component
public class GptRechargeAgent implements RechargeAgent {

    private final RemoteHttpRechargeClient remoteClient;
    private final AgentDescriptor descriptor;

    /**
     * 构造 GPT 代充 Agent 实例并声明动态凭据表单。
     *
     * @param remoteClient 通用远程 HTTP 上游调用客户端
     */
    public GptRechargeAgent(RemoteHttpRechargeClient remoteClient) {
        this.remoteClient = remoteClient;
        this.descriptor = new AgentDescriptor(
                GptAgentConstants.AGENT_CODE,
                GptAgentConstants.AGENT_NAME,
                GptAgentConstants.BRAND_BADGE,
                GptAgentConstants.SUBTITLE,
                GptAgentConstants.DEFAULT_SORT_ORDER,
                GptAgentConstants.ESTIMATED_DURATION_TEXT,
                GptAgentConstants.DEFAULT_SESSION_GUIDE_URL,
                GptAgentConstants.DEFAULT_HOW_TO_RECHARGE,
                GptAgentConstants.DEFAULT_HOW_TO_GET_SESSION,
                GptAgentConstants.HIGHLIGHT_BADGES,
                List.of(
                        new CredentialFieldSpec(
                                GptAgentConstants.FIELD_SESSION_TOKEN,
                                GptAgentConstants.LABEL_SESSION_TOKEN,
                                CredentialFieldType.TEXTAREA,
                                true,
                                GptAgentConstants.PLACEHOLDER_SESSION_TOKEN,
                                GptAgentConstants.HELPER_SESSION_TOKEN,
                                true
                        ),
                        new CredentialFieldSpec(
                                GptAgentConstants.FIELD_OPENAI_EMAIL,
                                GptAgentConstants.LABEL_OPENAI_EMAIL,
                                CredentialFieldType.TEXT,
                                false,
                                GptAgentConstants.PLACEHOLDER_OPENAI_EMAIL,
                                GptAgentConstants.HELPER_OPENAI_EMAIL,
                                false
                        )
                )
        );
    }

    @Override
    public AgentDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public void validateCredentials(Map<String, String> credentials) {
        String sessionPayload = credentials == null ? null : credentials.get(GptAgentConstants.FIELD_SESSION_TOKEN);
        if (sessionPayload == null || sessionPayload.isBlank()) {
            throw new AgentExecutionException(GptAgentConstants.ERR_SESSION_REQUIRED);
        }
        String trimmed = sessionPayload.trim();
        boolean validStructure = trimmed.length() >= GptAgentConstants.MIN_SESSION_LENGTH
                && trimmed.length() <= GptAgentConstants.MAX_SESSION_LENGTH
                && (trimmed.contains(GptAgentConstants.JSON_KEY_ACCESS_TOKEN)
                || trimmed.startsWith(GptAgentConstants.JWT_HEADER_PREFIX)
                || trimmed.contains(AgentSpiConstants.SANDBOX_FORCE_FAIL_MARKER));
        if (!validStructure) {
            throw new AgentExecutionException(GptAgentConstants.ERR_SESSION_INVALID);
        }
    }

    @Override
    public String maskCredentials(Map<String, String> credentials) {
        if (credentials == null) {
            return AgentSpiConstants.EMPTY_CREDENTIAL_MASK;
        }
        String maskedSession = CredentialMaskUtils.maskSecretValue(
                credentials.get(GptAgentConstants.FIELD_SESSION_TOKEN)
        );
        String email = credentials.get(GptAgentConstants.FIELD_OPENAI_EMAIL);
        if (email != null && !email.isBlank()) {
            return email.trim() + " / " + maskedSession;
        }
        return maskedSession;
    }

    @Override
    public RechargeExecutionOutcome executeRecharge(RechargeExecutionContext context) {
        validateCredentials(context.credentials());

        AgentRuntimeConfig config = context.runtimeConfig();
        AgentDriverMode mode = config != null && config.driverMode() != null
                ? config.driverMode()
                : AgentDriverMode.SANDBOX;

        if (mode == AgentDriverMode.HTTP_REMOTE) {
            context.publishStep(new RechargeStepUpdate(
                    AgentStepConstants.STEP_CODE_CHECK_ELIGIBILITY,
                    AgentStepConstants.STEP_TITLE_CHECK_ELIGIBILITY,
                    AgentStageStatus.COMPLETED,
                    AgentStepConstants.PROGRESS_CHECK_ELIGIBILITY,
                    GptAgentConstants.LOG_ELIGIBILITY_PASSED
            ));
            context.publishStep(new RechargeStepUpdate(
                    AgentStepConstants.STEP_CODE_SUBMIT_UPSTREAM,
                    AgentStepConstants.STEP_TITLE_SUBMIT_UPSTREAM,
                    AgentStageStatus.RUNNING,
                    AgentStepConstants.PROGRESS_SUBMIT_UPSTREAM,
                    String.format(GptAgentConstants.LOG_SUBMITTED_CHANNEL, context.planName())
            ));
            return remoteClient.invokeRemote(GptAgentConstants.AGENT_CODE, context);
        }

        return executeSandboxFlow(context);
    }

    @Override
    public AgentCallbackPayload parseCallback(String rawJsonBody) {
        return remoteClient.parseStandardCallback(rawJsonBody);
    }

    @Override
    public AgentHealthStatus checkHealth(AgentRuntimeConfig runtimeConfig) {
        return remoteClient.evaluateConfigHealth(GptAgentConstants.AGENT_CODE, runtimeConfig);
    }

    /**
     * 执行 GPT 沙箱模拟代充流程。
     */
    private RechargeExecutionOutcome executeSandboxFlow(RechargeExecutionContext context) {
        long delayMs = context.runtimeConfig() != null && context.runtimeConfig().sandboxStepDelayMs() >= 0
                ? context.runtimeConfig().sandboxStepDelayMs()
                : AgentSpiConstants.DEFAULT_SANDBOX_STEP_DELAY_MS;

        pauseQuietly(delayMs);
        context.publishStep(new RechargeStepUpdate(
                AgentStepConstants.STEP_CODE_CHECK_ELIGIBILITY,
                AgentStepConstants.STEP_TITLE_CHECK_ELIGIBILITY,
                AgentStageStatus.COMPLETED,
                AgentStepConstants.PROGRESS_CHECK_ELIGIBILITY,
                GptAgentConstants.LOG_ELIGIBILITY_PASSED
        ));

        String rawSession = context.credentials().getOrDefault(GptAgentConstants.FIELD_SESSION_TOKEN, "");
        pauseQuietly(delayMs);
        if (rawSession.contains(AgentSpiConstants.SANDBOX_FORCE_FAIL_MARKER)) {
            context.publishStep(new RechargeStepUpdate(
                    AgentStepConstants.STEP_CODE_SUBMIT_UPSTREAM,
                    AgentStepConstants.STEP_TITLE_SUBMIT_UPSTREAM,
                    AgentStageStatus.FAILED,
                    AgentStepConstants.PROGRESS_SUBMIT_UPSTREAM,
                    AgentSpiConstants.MSG_SANDBOX_FORCED_FAILURE
            ));
            return RechargeExecutionOutcome.failed(AgentSpiConstants.MSG_SANDBOX_FORCED_FAILURE);
        }

        context.publishStep(new RechargeStepUpdate(
                AgentStepConstants.STEP_CODE_SUBMIT_UPSTREAM,
                AgentStepConstants.STEP_TITLE_SUBMIT_UPSTREAM,
                AgentStageStatus.COMPLETED,
                AgentStepConstants.PROGRESS_SUBMIT_UPSTREAM,
                String.format(GptAgentConstants.LOG_SUBMITTED_CHANNEL, context.planName())
        ));

        pauseQuietly(delayMs);
        String receiptId = AgentSpiConstants.SANDBOX_RECEIPT_PREFIX + context.taskNo();
        context.publishStep(new RechargeStepUpdate(
                AgentStepConstants.STEP_CODE_FINALIZE,
                AgentStepConstants.STEP_TITLE_FINALIZE,
                AgentStageStatus.COMPLETED,
                AgentStepConstants.PROGRESS_COMPLETED,
                GptAgentConstants.LOG_SUCCESS_FINAL
        ));
        return RechargeExecutionOutcome.succeeded(receiptId, GptAgentConstants.LOG_SUCCESS_FINAL);
    }

    private void pauseQuietly(long millis) {
        if (millis <= 0L) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
