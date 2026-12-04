package com.stanautocard.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stanautocard.agent.common.model.AgentCallbackPayload;
import com.stanautocard.agent.common.model.AgentRuntimeConfig;
import com.stanautocard.agent.common.model.RechargeExecutionContext;
import com.stanautocard.agent.common.model.RechargeExecutionOutcome;
import com.stanautocard.agent.common.model.RechargeStepUpdate;
import com.stanautocard.agent.common.registry.RechargeAgentManager;
import com.stanautocard.agent.common.spi.RechargeAgent;
import com.stanautocard.constant.AgentStepConstants;
import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.dto.PageResult;
import com.stanautocard.model.dto.PortalDtos;
import com.stanautocard.model.entity.CardKey;
import com.stanautocard.model.entity.RechargePlan;
import com.stanautocard.model.entity.RechargeTask;
import com.stanautocard.model.enums.AgentStageStatus;
import com.stanautocard.model.enums.CardKeyStatus;
import com.stanautocard.model.enums.RechargeTaskStatus;
import com.stanautocard.repository.CardKeyRepository;
import com.stanautocard.repository.RechargeTaskRepository;
import com.stanautocard.util.TimeFormatUtils;
import jakarta.persistence.criteria.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 三步式代充核销核心工作流编排服务。
 * 通过 RechargeAgentManager 解耦调度具体业务 Agent，落实事务提交后异步执行与异常防吞卡保障。
 */
@Service
public class RechargeWorkflowService {

    private static final Logger log = LoggerFactory.getLogger(RechargeWorkflowService.class);
    private static final TypeReference<List<PortalDtos.TaskStepView>> STEP_LIST_TYPE = new TypeReference<>() {
    };

    private final CardKeyRepository cardKeyRepository;
    private final RechargeTaskRepository taskRepository;
    private final RechargeAgentManager agentManager;
    private final PortalSettingService portalSettingService;
    private final CardKeyService cardKeyService;
    private final ObjectMapper objectMapper;
    private final TaskExecutor workflowExecutor;
    private final TransactionTemplate txTemplate;
    private final SecureRandom secureRandom = new SecureRandom();

    public RechargeWorkflowService(
            CardKeyRepository cardKeyRepository,
            RechargeTaskRepository taskRepository,
            RechargeAgentManager agentManager,
            PortalSettingService portalSettingService,
            CardKeyService cardKeyService,
            ObjectMapper objectMapper,
            @Qualifier(CardTaskConstants.RECHARGE_EXECUTOR_BEAN) TaskExecutor workflowExecutor,
            PlatformTransactionManager transactionManager
    ) {
        this.cardKeyRepository = cardKeyRepository;
        this.taskRepository = taskRepository;
        this.agentManager = agentManager;
        this.portalSettingService = portalSettingService;
        this.cardKeyService = cardKeyService;
        this.objectMapper = objectMapper;
        this.workflowExecutor = workflowExecutor;
        this.txTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 步骤 1：验证卡密存在性、归属业务与可核销状态（不消耗卡密）。
     */
    @Transactional(readOnly = true)
    public PortalDtos.VerifyCardResponse verifyCard(PortalDtos.VerifyCardRequest req) {
        String normalizedCode = cardKeyService.normalizeCardCode(req.cardCode());
        CardKey card = cardKeyRepository.findByCardCode(normalizedCode)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_CARD_NOT_FOUND));

        RechargeAgent agent = portalSettingService.resolveExecutableAgent(card.getAgentCode());
        String agentName = agent.descriptor().agentName();

        if (req.expectedAgentCode() != null && !req.expectedAgentCode().isBlank()) {
            String expected = req.expectedAgentCode().trim().toLowerCase(Locale.ROOT);
            if (!expected.equals(card.getAgentCode())) {
                throw new BusinessException(String.format(MessageConstants.ERR_CARD_AGENT_MISMATCH, agentName));
            }
        }

        if (!portalSettingService.isAgentEnabled(card.getAgentCode())) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_DISABLED, agentName));
        }

        if (card.getStatus() == CardKeyStatus.USED) {
            throw new BusinessException(String.format(MessageConstants.ERR_CARD_ALREADY_USED, card.getUsedAt()));
        }
        if (card.getStatus() == CardKeyStatus.DISABLED) {
            throw new BusinessException(MessageConstants.ERR_CARD_DISABLED);
        }

        RechargePlan plan = portalSettingService.getRequiredPlan(card.getPlanId());

        // 若卡密当前正处于 RECHARGING 执行中，直接返回活跃任务单号供前端恢复实时进度视图
        return new PortalDtos.VerifyCardResponse(
                card.getCardCode(),
                card.getStatus().name(),
                card.getStatus().getLabel(),
                card.getStatus().isRedeemable(),
                card.getLastTaskNo(),
                card.getAgentCode(),
                agentName,
                portalSettingService.resolveAgentRoutePath(card.getAgentCode()),
                plan.getId(),
                plan.getPlanName(),
                plan.getTierCode(),
                plan.getPriceText()
        );
    }

    /**
     * 步骤 2：调用目标 Agent 模块执行凭据合法性预检并返回安全脱敏摘要。
     */
    @Transactional(readOnly = true)
    public PortalDtos.ValidateCredentialResponse validateCredential(PortalDtos.ValidateCredentialRequest req) {
        RechargeAgent agent = portalSettingService.resolveExecutableAgent(req.agentCode());
        Map<String, String> safeCredentials = req.credentials() == null ? Map.of() : req.credentials();
        agent.validateCredentials(safeCredentials);
        return new PortalDtos.ValidateCredentialResponse(true, agent.maskCredentials(safeCredentials));
    }

    /**
     * 步骤 3：锁定卡密、创建代充任务单并在事务成功提交后异步启动 Agent 执行流水线。
     */
    @Transactional
    public PortalDtos.TaskProgressResponse submitRecharge(PortalDtos.SubmitRechargeRequest req) {
        String normalizedCode = cardKeyService.normalizeCardCode(req.cardCode());
        CardKey card = cardKeyRepository.findByCardCode(normalizedCode)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_CARD_NOT_FOUND));

        RechargeAgent agent = portalSettingService.resolveExecutableAgent(card.getAgentCode());
        String agentName = agent.descriptor().agentName();

        if (req.agentCode() != null && !req.agentCode().isBlank()
                && !req.agentCode().trim().equalsIgnoreCase(card.getAgentCode())) {
            throw new BusinessException(String.format(MessageConstants.ERR_CARD_AGENT_MISMATCH, agentName));
        }

        if (!portalSettingService.isAgentEnabled(card.getAgentCode())) {
            throw new BusinessException(String.format(MessageConstants.ERR_AGENT_DISABLED, agentName));
        }

        if (card.getStatus() == CardKeyStatus.RECHARGING) {
            throw new BusinessException(String.format(MessageConstants.ERR_CARD_RECHARGING_LOCKED, card.getLastTaskNo()));
        }
        if (card.getStatus() == CardKeyStatus.USED) {
            throw new BusinessException(String.format(MessageConstants.ERR_CARD_ALREADY_USED, card.getUsedAt()));
        }
        if (!card.getStatus().isRedeemable()) {
            throw new BusinessException(MessageConstants.ERR_CARD_DISABLED);
        }

        // 先执行凭据合法性校验，校验不通过时绝不锁定或变更卡密状态
        Map<String, String> credentialsCopy = req.credentials() == null
                ? Map.of()
                : new LinkedHashMap<>(req.credentials());
        agent.validateCredentials(credentialsCopy);

        RechargePlan plan = portalSettingService.getRequiredPlan(card.getPlanId());
        AgentRuntimeConfig runtimeConfig = portalSettingService.buildAgentRuntimeConfig(card.getAgentCode());

        String now = TimeFormatUtils.nowStandard();
        String taskNo = generateTaskNo();

        List<PortalDtos.TaskStepView> initialSteps = new ArrayList<>();
        initialSteps.add(new PortalDtos.TaskStepView(
                AgentStepConstants.STEP_CODE_VERIFY_CARD,
                AgentStepConstants.STEP_TITLE_VERIFY_CARD,
                AgentStageStatus.COMPLETED.name(),
                AgentStageStatus.COMPLETED.getLabel(),
                AgentStepConstants.PROGRESS_VERIFY_CARD,
                String.format(MessageConstants.MSG_STAGE_CARD_LOCKED, plan.getPlanName()),
                now
        ));

        card.setStatus(CardKeyStatus.RECHARGING);
        card.setLastTaskNo(taskNo);
        card.setUpdatedAt(now);
        cardKeyRepository.save(card);

        RechargeTask task = new RechargeTask();
        task.setTaskNo(taskNo);
        task.setCardId(card.getId());
        task.setCardCode(card.getCardCode());
        task.setPlanId(plan.getId());
        task.setPlanName(plan.getPlanName());
        task.setTierCode(plan.getTierCode());
        task.setAgentCode(card.getAgentCode());
        task.setDriverMode(runtimeConfig.driverMode());
        task.setMaskedCredential(agent.maskCredentials(credentialsCopy));
        task.setStatus(RechargeTaskStatus.PROCESSING);
        task.setProgressPercent(AgentStepConstants.PROGRESS_VERIFY_CARD);
        task.setCurrentStepTitle(AgentStepConstants.STEP_TITLE_VERIFY_CARD);
        task.setStepsJson(writeStepsJson(initialSteps));
        task.setResultMessage(MessageConstants.MSG_TASK_QUEUED);
        task.setCreatedAt(now);
        task.setUpdatedAt(now);
        RechargeTask savedTask = taskRepository.save(task);

        // 在当前 SQLite 事务真正提交后再向异步线程池派发任务，确保工作线程读取到最新任务记录
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                workflowExecutor.execute(() -> runAsyncAgentExecution(taskNo, credentialsCopy, runtimeConfig));
            }
        });

        return toPublicTaskResponse(savedTask);
    }

    /**
     * 前台实时轮询获取任务单进度与阶段日志。
     */
    @Transactional(readOnly = true)
    public PortalDtos.TaskProgressResponse getPublicTaskProgress(String taskNo) {
        RechargeTask task = taskRepository.findByTaskNo(taskNo.trim())
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_TASK_NOT_FOUND));
        return toPublicTaskResponse(task);
    }

    /**
     * 接收并处理来自远程上游通道的异步 Webhook 回调通知（仅限管理与回调端口访问）。
     */
    @Transactional
    public PortalDtos.TaskProgressResponse handleAgentCallback(
            String agentCode,
            String providedSecretHeader,
            String rawJsonBody
    ) {
        RechargeAgent agent = portalSettingService.resolveExecutableAgent(agentCode);
        String expectedSecret = portalSettingService.getDecryptedCallbackSecret(agent.descriptor().agentCode());
        if (expectedSecret != null && !expectedSecret.isBlank()) {
            if (providedSecretHeader == null || !MessageDigest.isEqual(
                    providedSecretHeader.trim().getBytes(StandardCharsets.UTF_8),
                    expectedSecret.trim().getBytes(StandardCharsets.UTF_8))) {
                throw new BusinessException(HttpHeaderConstants.CODE_FORBIDDEN, MessageConstants.ERR_CALLBACK_SIGNATURE_INVALID);
            }
        }

        AgentCallbackPayload payload = agent.parseCallback(rawJsonBody);
        RechargeTask task = taskRepository.findByTaskNo(payload.taskNo())
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_TASK_NOT_FOUND));

        // 幂等保护：若任务已处于终态则直接返回当前状态
        if (task.getStatus() == RechargeTaskStatus.SUCCESS || task.getStatus() == RechargeTaskStatus.FAILED) {
            return toPublicTaskResponse(task);
        }

        if (payload.success()) {
            finalizeTaskSuccess(task, payload.upstreamOrderId(), payload.message());
        } else {
            finalizeTaskFailure(task, payload.message());
        }
        return toPublicTaskResponse(task);
    }

    /**
     * 管理后台分页筛选查询代充任务审计记录。
     */
    @Transactional(readOnly = true)
    public PageResult<AdminDtos.AdminTaskView> queryAdminTasks(
            String agentCode,
            RechargeTaskStatus status,
            String keyword,
            int page,
            int size
    ) {
        int safePage = Math.max(page, CardTaskConstants.DEFAULT_PAGE_INDEX);
        int safeSize = Math.min(Math.max(size, 1), CardTaskConstants.MAX_PAGE_SIZE);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "id"));

        Specification<RechargeTask> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (agentCode != null && !agentCode.isBlank()) {
                predicates.add(cb.equal(root.get("agentCode"), agentCode.trim().toLowerCase(Locale.ROOT)));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (keyword != null && !keyword.isBlank()) {
                String pattern = "%" + keyword.trim().toUpperCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.upper(root.get("taskNo")), pattern),
                        cb.like(cb.upper(root.get("cardCode")), pattern),
                        cb.like(cb.upper(root.get("upstreamOrderId")), pattern)
                ));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };

        Page<RechargeTask> taskPage = taskRepository.findAll(spec, pageable);
        List<AdminDtos.AdminTaskView> items = taskPage.getContent()
                .stream()
                .map(this::toAdminTaskView)
                .toList();

        return new PageResult<>(
                items,
                taskPage.getNumber(),
                taskPage.getSize(),
                taskPage.getTotalElements(),
                taskPage.getTotalPages()
        );
    }

    /**
     * 管理员手动将异常滞留或失败任务关联的卡密强制恢复为 UNUSED 待激活状态。
     */
    @Transactional
    public AdminDtos.AdminTaskView resetTaskAndUnlockCard(Long taskId) {
        RechargeTask task = taskRepository.findById(taskId)
                .orElseThrow(() -> new BusinessException(HttpHeaderConstants.CODE_NOT_FOUND, MessageConstants.ERR_TASK_NOT_FOUND));
        if (task.getStatus() == RechargeTaskStatus.SUCCESS) {
            throw new BusinessException(MessageConstants.ERR_TASK_CANNOT_RESET);
        }

        String now = TimeFormatUtils.nowStandard();
        if (task.getStatus() == RechargeTaskStatus.PROCESSING || task.getStatus() == RechargeTaskStatus.PENDING) {
            task.setStatus(RechargeTaskStatus.FAILED);
            task.setFinishedAt(now);
            task.setUpdatedAt(now);
            taskRepository.save(task);
        }

        cardKeyRepository.findById(task.getCardId()).ifPresent(card -> {
            if (card.getStatus() != CardKeyStatus.USED) {
                card.setStatus(CardKeyStatus.UNUSED);
                card.setUpdatedAt(now);
                cardKeyRepository.save(card);
            }
        });
        return toAdminTaskView(task);
    }

    // ==================== 异步工作引擎与细粒度事务持久化 ====================

    private void runAsyncAgentExecution(
            String taskNo,
            Map<String, String> credentials,
            AgentRuntimeConfig runtimeConfig
    ) {
        try {
            RechargeTask snapshot = txTemplate.execute(status -> taskRepository.findByTaskNo(taskNo).orElse(null));
            if (snapshot == null) {
                return;
            }
            RechargeAgent agent = txTemplate.execute(status -> portalSettingService.resolveExecutableAgent(snapshot.getAgentCode()));

            RechargeExecutionContext context = new RechargeExecutionContext(
                    snapshot.getTaskNo(),
                    snapshot.getCardCode(),
                    snapshot.getTierCode(),
                    snapshot.getPlanName(),
                    credentials,
                    runtimeConfig,
                    stepUpdate -> recordStepProgress(taskNo, stepUpdate)
            );

            RechargeExecutionOutcome outcome = agent.executeRecharge(context);

            txTemplate.executeWithoutResult(txStatus -> {
                RechargeTask latestTask = taskRepository.findByTaskNo(taskNo).orElse(null);
                if (latestTask == null
                        || latestTask.getStatus() == RechargeTaskStatus.SUCCESS
                        || latestTask.getStatus() == RechargeTaskStatus.FAILED) {
                    return;
                }
                if (outcome.pendingCallback()) {
                    latestTask.setUpstreamOrderId(outcome.upstreamOrderId());
                    latestTask.setResultMessage(outcome.message());
                    latestTask.setUpdatedAt(TimeFormatUtils.nowStandard());
                    taskRepository.save(latestTask);
                } else if (outcome.success()) {
                    finalizeTaskSuccess(latestTask, outcome.upstreamOrderId(), outcome.message());
                } else {
                    finalizeTaskFailure(latestTask, outcome.message());
                }
            });
        } catch (Exception ex) {
            log.error("代充异步工作流捕获未预期异常, taskNo={}", taskNo, ex);
            txTemplate.executeWithoutResult(txStatus -> taskRepository.findByTaskNo(taskNo)
                    .ifPresent(t -> finalizeTaskFailure(t, ex.getMessage())));
        }
    }

    private void recordStepProgress(String taskNo, RechargeStepUpdate stepUpdate) {
        txTemplate.executeWithoutResult(txStatus -> {
            RechargeTask task = taskRepository.findByTaskNo(taskNo).orElse(null);
            if (task == null || task.getStatus() != RechargeTaskStatus.PROCESSING) {
                return;
            }
            String now = TimeFormatUtils.nowStandard();
            List<PortalDtos.TaskStepView> steps = new ArrayList<>(parseStepsJson(task.getStepsJson()));
            PortalDtos.TaskStepView view = new PortalDtos.TaskStepView(
                    stepUpdate.stepCode(),
                    stepUpdate.stepTitle(),
                    stepUpdate.status().name(),
                    stepUpdate.status().getLabel(),
                    stepUpdate.progressPercent(),
                    stepUpdate.detailMessage(),
                    now
            );

            int existingIdx = -1;
            for (int i = 0; i < steps.size(); i++) {
                if (steps.get(i).stepCode().equals(stepUpdate.stepCode())) {
                    existingIdx = i;
                    break;
                }
            }
            if (existingIdx >= 0) {
                steps.set(existingIdx, view);
            } else {
                steps.add(view);
            }

            task.setProgressPercent(stepUpdate.progressPercent());
            task.setCurrentStepTitle(stepUpdate.stepTitle());
            task.setResultMessage(stepUpdate.detailMessage());
            task.setStepsJson(writeStepsJson(steps));
            task.setUpdatedAt(now);
            taskRepository.save(task);
        });
    }

    private void finalizeTaskSuccess(RechargeTask task, String upstreamOrderId, String message) {
        String now = TimeFormatUtils.nowStandard();
        List<PortalDtos.TaskStepView> steps = new ArrayList<>(parseStepsJson(task.getStepsJson()));
        boolean hasFinalize = steps.stream().anyMatch(s -> AgentStepConstants.STEP_CODE_FINALIZE.equals(s.stepCode()));
        if (!hasFinalize) {
            steps.add(new PortalDtos.TaskStepView(
                    AgentStepConstants.STEP_CODE_FINALIZE,
                    AgentStepConstants.STEP_TITLE_FINALIZE,
                    AgentStageStatus.COMPLETED.name(),
                    AgentStageStatus.COMPLETED.getLabel(),
                    AgentStepConstants.PROGRESS_COMPLETED,
                    message,
                    now
            ));
        }

        task.setStatus(RechargeTaskStatus.SUCCESS);
        task.setProgressPercent(AgentStepConstants.PROGRESS_COMPLETED);
        task.setCurrentStepTitle(AgentStepConstants.STEP_TITLE_FINALIZE);
        if (upstreamOrderId != null && !upstreamOrderId.isBlank()) {
            task.setUpstreamOrderId(upstreamOrderId);
        }
        task.setResultMessage(message);
        task.setStepsJson(writeStepsJson(steps));
        task.setFinishedAt(now);
        task.setUpdatedAt(now);
        taskRepository.save(task);

        cardKeyRepository.findById(task.getCardId()).ifPresent(card -> {
            card.setStatus(CardKeyStatus.USED);
            card.setUsedAt(now);
            card.setUpdatedAt(now);
            cardKeyRepository.save(card);
        });
    }

    private void finalizeTaskFailure(RechargeTask task, String errorReason) {
        String now = TimeFormatUtils.nowStandard();
        String safeReason = (errorReason == null || errorReason.isBlank())
                ? MessageConstants.ERR_INTERNAL_SERVER
                : errorReason;
        String finalMsg = safeReason.endsWith(MessageConstants.MSG_CARD_KEPT_SAFE_SUFFIX)
                ? safeReason
                : safeReason + MessageConstants.MSG_CARD_KEPT_SAFE_SUFFIX;

        task.setStatus(RechargeTaskStatus.FAILED);
        task.setResultMessage(finalMsg);
        task.setFinishedAt(now);
        task.setUpdatedAt(now);
        taskRepository.save(task);

        // 防吞卡核心逻辑：上游失败或异常时将卡密置为 FAILED（isRedeemable=true），用户可修正凭据后再次提交
        cardKeyRepository.findById(task.getCardId()).ifPresent(card -> {
            if (card.getStatus() != CardKeyStatus.USED) {
                card.setStatus(CardKeyStatus.FAILED);
                card.setUpdatedAt(now);
                cardKeyRepository.save(card);
            }
        });
    }

    private PortalDtos.TaskProgressResponse toPublicTaskResponse(RechargeTask task) {
        return new PortalDtos.TaskProgressResponse(
                task.getTaskNo(),
                task.getCardCode(),
                task.getAgentCode(),
                portalSettingService.resolveAgentName(task.getAgentCode()),
                task.getPlanName(),
                task.getTierCode(),
                task.getMaskedCredential(),
                task.getStatus().name(),
                task.getStatus().getLabel(),
                task.getProgressPercent(),
                task.getCurrentStepTitle(),
                task.getUpstreamOrderId(),
                task.getResultMessage(),
                task.getStatus() == RechargeTaskStatus.FAILED,
                task.getCreatedAt(),
                task.getFinishedAt(),
                parseStepsJson(task.getStepsJson())
        );
    }

    private AdminDtos.AdminTaskView toAdminTaskView(RechargeTask task) {
        return new AdminDtos.AdminTaskView(
                task.getId(),
                task.getTaskNo(),
                task.getCardCode(),
                task.getAgentCode(),
                portalSettingService.resolveAgentName(task.getAgentCode()),
                task.getPlanName(),
                task.getTierCode(),
                task.getDriverMode().name(),
                task.getDriverMode().getLabel(),
                task.getMaskedCredential(),
                task.getStatus().name(),
                task.getStatus().getLabel(),
                task.getProgressPercent(),
                task.getCurrentStepTitle(),
                task.getUpstreamOrderId(),
                task.getResultMessage(),
                task.getCreatedAt(),
                task.getFinishedAt(),
                parseStepsJson(task.getStepsJson())
        );
    }

    private String generateTaskNo() {
        String alphabet = CardTaskConstants.CARD_ALPHABET;
        StringBuilder rand = new StringBuilder(CardTaskConstants.TASK_NO_RANDOM_LEN);
        for (int i = 0; i < CardTaskConstants.TASK_NO_RANDOM_LEN; i++) {
            rand.append(alphabet.charAt(secureRandom.nextInt(alphabet.length())));
        }
        return CardTaskConstants.TASK_NO_PREFIX
                + TimeFormatUtils.nowCompact()
                + rand;
    }

    private List<PortalDtos.TaskStepView> parseStepsJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, STEP_LIST_TYPE);
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeStepsJson(List<PortalDtos.TaskStepView> steps) {
        try {
            return objectMapper.writeValueAsString(steps);
        } catch (Exception ex) {
            return CardTaskConstants.EMPTY_JSON_ARRAY;
        }
    }
}
