package com.stanautocard.agent.gemini.service;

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
import com.stanautocard.constant.GeminiAgentConstants;
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.AgentStageStatus;
import com.stanautocard.model.enums.CredentialFieldType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Google Gemini Pro / Ultra 代充业务具体实现模块。
 * 独立归属 gemini-agent 子工程，仅通过 agent-common 接口向主系统提供能力。
 */
@Component
public class GeminiRechargeAgent implements RechargeAgent {

    private final RemoteHttpRechargeClient remoteClient;
    private final AgentDescriptor descriptor;

    /**
     * 构造 Gemini 代充 Agent 实例并初始化静态能力描述。
     *
     * @param remoteClient 通用远程 HTTP 上游调用客户端
     */
    public GeminiRechargeAgent(RemoteHttpRechargeClient remoteClient) {
        this.remoteClient = remoteClient;
        this.descriptor = new AgentDescriptor(
                GeminiAgentConstants.AGENT_CODE,
                GeminiAgentConstants.AGENT_NAME,
                GeminiAgentConstants.BRAND_BADGE,
                GeminiAgentConstants.SUBTITLE,
                GeminiAgentConstants.DEFAULT_SORT_ORDER,
                GeminiAgentConstants.ESTIMATED_DURATION_TEXT,
                GeminiAgentConstants.DEFAULT_TOKEN_GUIDE_URL,
                GeminiAgentConstants.DEFAULT_HOW_TO_RECHARGE,
                GeminiAgentConstants.DEFAULT_HOW_TO_GET_TOKEN,
                GeminiAgentConstants.HIGHLIGHT_BADGES,
                List.of(
                        new CredentialFieldSpec(
                                GeminiAgentConstants.FIELD_ACCESS_TOKEN,
                                GeminiAgentConstants.LABEL_ACCESS_TOKEN,
                                CredentialFieldType.TEXTAREA,
                                true,
                                GeminiAgentConstants.PLACEHOLDER_ACCESS_TOKEN,
                                GeminiAgentConstants.HELPER_ACCESS_TOKEN,
                                true
                        ),
                        new CredentialFieldSpec(
                                GeminiAgentConstants.FIELD_ACCOUNT_EMAIL,
                                GeminiAgentConstants.LABEL_ACCOUNT_EMAIL,
                                CredentialFieldType.TEXT,
                                false,
                                GeminiAgentConstants.PLACEHOLDER_ACCOUNT_EMAIL,
                                GeminiAgentConstants.HELPER_ACCOUNT_EMAIL,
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
        String token = credentials == null ? null : credentials.get(GeminiAgentConstants.FIELD_ACCESS_TOKEN);
        if (token == null || token.isBlank()) {
            throw new AgentExecutionException(GeminiAgentConstants.ERR_TOKEN_REQUIRED);
        }
        String trimmedToken = token.trim();
        if (trimmedToken.length() < GeminiAgentConstants.MIN_TOKEN_LENGTH
                || trimmedToken.length() > GeminiAgentConstants.MAX_TOKEN_LENGTH) {
            throw new AgentExecutionException(GeminiAgentConstants.ERR_TOKEN_TOO_SHORT);
        }

        String email = credentials.get(GeminiAgentConstants.FIELD_ACCOUNT_EMAIL);
        if (email != null && !email.isBlank() && !email.trim().contains(GeminiAgentConstants.EMAIL_AT_SYMBOL)) {
            throw new AgentExecutionException(GeminiAgentConstants.ERR_EMAIL_INVALID);
        }
    }

    @Override
    public String maskCredentials(Map<String, String> credentials) {
        if (credentials == null) {
            return AgentSpiConstants.EMPTY_CREDENTIAL_MASK;
        }
        String maskedToken = CredentialMaskUtils.maskSecretValue(
                credentials.get(GeminiAgentConstants.FIELD_ACCESS_TOKEN)
        );
        String email = credentials.get(GeminiAgentConstants.FIELD_ACCOUNT_EMAIL);
        if (email != null && !email.isBlank()) {
            return email.trim() + " / " + maskedToken;
        }
        return maskedToken;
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
                    GeminiAgentConstants.LOG_ELIGIBILITY_PASSED
            ));
            context.publishStep(new RechargeStepUpdate(
                    AgentStepConstants.STEP_CODE_SUBMIT_UPSTREAM,
                    AgentStepConstants.STEP_TITLE_SUBMIT_UPSTREAM,
                    AgentStageStatus.RUNNING,
                    AgentStepConstants.PROGRESS_SUBMIT_UPSTREAM,
                    String.format(GeminiAgentConstants.LOG_SUBMITTED_CHANNEL, context.planName())
            ));
            return remoteClient.invokeRemote(GeminiAgentConstants.AGENT_CODE, context);
        }

        return executeSandboxFlow(context);
    }

    @Override
    public AgentCallbackPayload parseCallback(String rawJsonBody) {
        return remoteClient.parseStandardCallback(rawJsonBody);
    }

    @Override
    public AgentHealthStatus checkHealth(AgentRuntimeConfig runtimeConfig) {
        return remoteClient.evaluateConfigHealth(GeminiAgentConstants.AGENT_CODE, runtimeConfig);
    }

    /**
     * 执行沙箱全链路模拟代充流程，支持演示阶段实时反馈及 MOCK_FAIL 失败防吞卡测试。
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
                GeminiAgentConstants.LOG_ELIGIBILITY_PASSED
        ));

        String rawToken = context.credentials().getOrDefault(GeminiAgentConstants.FIELD_ACCESS_TOKEN, "");
        pauseQuietly(delayMs);
        if (rawToken.contains(AgentSpiConstants.SANDBOX_FORCE_FAIL_MARKER)) {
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
                String.format(GeminiAgentConstants.LOG_SUBMITTED_CHANNEL, context.planName())
        ));

        pauseQuietly(delayMs);
        String receiptId = AgentSpiConstants.SANDBOX_RECEIPT_PREFIX + context.taskNo();
        context.publishStep(new RechargeStepUpdate(
                AgentStepConstants.STEP_CODE_FINALIZE,
                AgentStepConstants.STEP_TITLE_FINALIZE,
                AgentStageStatus.COMPLETED,
                AgentStepConstants.PROGRESS_COMPLETED,
                GeminiAgentConstants.LOG_SUCCESS_FINAL
        ));
        return RechargeExecutionOutcome.succeeded(receiptId, GeminiAgentConstants.LOG_SUCCESS_FINAL);
    }

    /**
     * 沙箱阶段演练微停顿，若线程中断则保持中断标记。
     */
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
