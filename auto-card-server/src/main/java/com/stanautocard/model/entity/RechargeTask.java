package com.stanautocard.model.entity;

import com.stanautocard.model.enums.AgentDriverMode;
import com.stanautocard.model.enums.RechargeTaskStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 代充执行任务审计持久化实体。
 */
@Entity
@Table(name = "recharge_tasks")
public class RechargeTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "task_no", nullable = false, unique = true)
    private String taskNo;

    @Column(name = "card_id", nullable = false)
    private Long cardId;

    @Column(name = "card_code", nullable = false)
    private String cardCode;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "plan_name", nullable = false)
    private String planName;

    @Column(name = "tier_code", nullable = false)
    private String tierCode;

    @Column(name = "agent_code", nullable = false)
    private String agentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "driver_mode", nullable = false)
    private AgentDriverMode driverMode;

    @Column(name = "masked_credential", nullable = false)
    private String maskedCredential;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private RechargeTaskStatus status;

    @Column(name = "progress_percent", nullable = false)
    private Integer progressPercent;

    @Column(name = "current_step_title")
    private String currentStepTitle;

    @Column(name = "steps_json", nullable = false)
    private String stepsJson;

    @Column(name = "upstream_order_id")
    private String upstreamOrderId;

    @Column(name = "result_message")
    private String resultMessage;

    @Column(name = "finished_at")
    private String finishedAt;

    @Column(name = "created_at", nullable = false)
    private String createdAt;

    @Column(name = "updated_at", nullable = false)
    private String updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTaskNo() {
        return taskNo;
    }

    public void setTaskNo(String taskNo) {
        this.taskNo = taskNo;
    }

    public Long getCardId() {
        return cardId;
    }

    public void setCardId(Long cardId) {
        this.cardId = cardId;
    }

    public String getCardCode() {
        return cardCode;
    }

    public void setCardCode(String cardCode) {
        this.cardCode = cardCode;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public String getPlanName() {
        return planName;
    }

    public void setPlanName(String planName) {
        this.planName = planName;
    }

    public String getTierCode() {
        return tierCode;
    }

    public void setTierCode(String tierCode) {
        this.tierCode = tierCode;
    }

    public String getAgentCode() {
        return agentCode;
    }

    public void setAgentCode(String agentCode) {
        this.agentCode = agentCode;
    }

    public AgentDriverMode getDriverMode() {
        return driverMode;
    }

    public void setDriverMode(AgentDriverMode driverMode) {
        this.driverMode = driverMode;
    }

    public String getMaskedCredential() {
        return maskedCredential;
    }

    public void setMaskedCredential(String maskedCredential) {
        this.maskedCredential = maskedCredential;
    }

    public RechargeTaskStatus getStatus() {
        return status;
    }

    public void setStatus(RechargeTaskStatus status) {
        this.status = status;
    }

    public Integer getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(Integer progressPercent) {
        this.progressPercent = progressPercent;
    }

    public String getCurrentStepTitle() {
        return currentStepTitle;
    }

    public void setCurrentStepTitle(String currentStepTitle) {
        this.currentStepTitle = currentStepTitle;
    }

    public String getStepsJson() {
        return stepsJson;
    }

    public void setStepsJson(String stepsJson) {
        this.stepsJson = stepsJson;
    }

    public String getUpstreamOrderId() {
        return upstreamOrderId;
    }

    public void setUpstreamOrderId(String upstreamOrderId) {
        this.upstreamOrderId = upstreamOrderId;
    }

    public String getResultMessage() {
        return resultMessage;
    }

    public void setResultMessage(String resultMessage) {
        this.resultMessage = resultMessage;
    }

    public String getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(String finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
