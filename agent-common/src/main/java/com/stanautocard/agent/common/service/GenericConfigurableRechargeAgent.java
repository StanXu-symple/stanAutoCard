package com.stanautocard.agent.common.service;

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
import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.AgentStageStatus;
import com.stanautocard.model.enums.CredentialFieldType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 通用动态可配置代充 Agent 实现类。
 * 用于承载管理员在后台动态新增的任意代充业务类型（如 Claude 代充、Cursor 代充等），
 * 完整支持动态凭据表单校验、脱敏审计、沙箱全流程演练与远程 HTTP 上游通道调用。
 */
public class GenericConfigurableRechargeAgent implements RechargeAgent {

    private final AgentDescriptor descriptor;
    private final RemoteHttpRechargeClient remoteClient;

    /**
     * 根据后台持久化的动态业务描述符构造通用代充 Agent 实例。
     *
     * @param descriptor   动态代充业务描述符
     * @param remoteClient 通用远程 HTTP 调用客户端
     */
    public GenericConfigurableRechargeAgent(AgentDescriptor descriptor, RemoteHttpRechargeClient remoteClient) {
        this.descriptor = descriptor;
        this.remoteClient = remoteClient;
    }

    /**
     * 构造动态新增代充类型的默认双字段凭据表单（必填授权凭据框 + 选填账号核对框）。
     *
     * @return 默认凭据字段规格列表
     */
    public static List<CredentialFieldSpec> defaultCredentialFields() {
        return List.of(
                new CredentialFieldSpec(
                        AgentSpiConstants.DEFAULT_DYNAMIC_TOKEN_KEY,
                        AgentSpiConstants.DEFAULT_DYNAMIC_TOKEN_LABEL,
                        CredentialFieldType.TEXTAREA,
                        true,
                        AgentSpiConstants.DEFAULT_DYNAMIC_TOKEN_PLACEHOLDER,
                        AgentSpiConstants.DEFAULT_DYNAMIC_TOKEN_HELPER,
                        true
                ),
                new CredentialFieldSpec(
                        AgentSpiConstants.DEFAULT_DYNAMIC_ACCOUNT_KEY,
                        AgentSpiConstants.DEFAULT_DYNAMIC_ACCOUNT_LABEL,
                        CredentialFieldType.TEXT,
                        false,
                        AgentSpiConstants.DEFAULT_DYNAMIC_ACCOUNT_PLACEHOLDER,
                        "",
                        false
                )
        );
    }

    @Override
    public AgentDescriptor descriptor() {
        return descriptor;
    }

    @Override
    public void validateCredentials(Map<String, String> credentials) {
        List<CredentialFieldSpec> fields = descriptor.credentialFields();
        if (fields == null || fields.isEmpty()) {
            return;
        }
        Map<String, String> safeMap = credentials == null ? Map.of() : credentials;
        for (CredentialFieldSpec spec : fields) {
            String val = safeMap.get(spec.fieldKey());
            if (spec.required()) {
                if (val == null || val.isBlank()) {
                    throw new AgentExecutionException(
                            String.format(AgentSpiConstants.ERR_DYNAMIC_FIELD_REQUIRED, spec.label())
                    );
                }
                int len = val.trim().length();
                if (len < AgentSpiConstants.MIN_DYNAMIC_CREDENTIAL_LENGTH
                        || len > AgentSpiConstants.MAX_DYNAMIC_CREDENTIAL_LENGTH) {
                    throw new AgentExecutionException(String.format(
                            AgentSpiConstants.ERR_DYNAMIC_FIELD_TOO_SHORT,
                            spec.label(),
                            AgentSpiConstants.MIN_DYNAMIC_CREDENTIAL_LENGTH
                    ));
                }
            }
        }
    }

    @Override
    public String maskCredentials(Map<String, String> credentials) {
        if (credentials == null || credentials.isEmpty()) {
            return AgentSpiConstants.EMPTY_CREDENTIAL_MASK;
        }
        List<String> parts = new ArrayList<>();
        for (CredentialFieldSpec spec : descriptor.credentialFields()) {
            String raw = credentials.get(spec.fieldKey());
            if (raw == null || raw.isBlank()) {
                continue;
            }
            if (spec.required() || spec.fieldType() == CredentialFieldType.PASSWORD || spec.monospace()) {
                parts.add(CredentialMaskUtils.maskSecretValue(raw));
            } else {
                parts.add(raw.trim());
            }
        }
        return parts.isEmpty() ? AgentSpiConstants.EMPTY_CREDENTIAL_MASK : String.join(" / ", parts);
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
                    String.format(AgentSpiConstants.LOG_DYNAMIC_ELIGIBILITY_OK, descriptor.agentName())
            ));
            context.publishStep(new RechargeStepUpdate(
                    AgentStepConstants.STEP_CODE_SUBMIT_UPSTREAM,
                    AgentStepConstants.STEP_TITLE_SUBMIT_UPSTREAM,
                    AgentStageStatus.RUNNING,
                    AgentStepConstants.PROGRESS_SUBMIT_UPSTREAM,
                    String.format(AgentSpiConstants.LOG_DYNAMIC_SUBMIT_CHANNEL, descriptor.agentName(), context.planName())
            ));
            return remoteClient.invokeRemote(descriptor.agentCode(), context);
        }

        return executeSandboxFlow(context);
    }

    @Override
    public AgentCallbackPayload parseCallback(String rawJsonBody) {
        return remoteClient.parseStandardCallback(rawJsonBody);
    }

    @Override
    public AgentHealthStatus checkHealth(AgentRuntimeConfig runtimeConfig) {
        return remoteClient.evaluateConfigHealth(descriptor.agentCode(), runtimeConfig);
    }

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
                String.format(AgentSpiConstants.LOG_DYNAMIC_ELIGIBILITY_OK, descriptor.agentName())
        ));

        boolean forceFail = context.credentials() != null && context.credentials().values().stream()
                .anyMatch(v -> v != null && v.contains(AgentSpiConstants.SANDBOX_FORCE_FAIL_MARKER));

        pauseQuietly(delayMs);
        if (forceFail) {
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
                String.format(AgentSpiConstants.LOG_DYNAMIC_SUBMIT_CHANNEL, descriptor.agentName(), context.planName())
        ));

        pauseQuietly(delayMs);
        String receiptId = AgentSpiConstants.SANDBOX_RECEIPT_PREFIX + context.taskNo();
        String finalMsg = String.format(AgentSpiConstants.LOG_DYNAMIC_SUCCESS_FINAL, descriptor.agentName());
        context.publishStep(new RechargeStepUpdate(
                AgentStepConstants.STEP_CODE_FINALIZE,
                AgentStepConstants.STEP_TITLE_FINALIZE,
                AgentStageStatus.COMPLETED,
                AgentStepConstants.PROGRESS_COMPLETED,
                finalMsg
        ));
        return RechargeExecutionOutcome.succeeded(receiptId, finalMsg);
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
