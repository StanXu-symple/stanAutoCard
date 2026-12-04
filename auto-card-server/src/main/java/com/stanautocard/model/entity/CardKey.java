package com.stanautocard.model.entity;

import com.stanautocard.model.enums.CardKeyStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * 充值卡密库存持久化实体。
 * 使用 @Version 乐观锁杜绝同一张卡密被高并发重复提交核销。
 */
@Entity
@Table(name = "card_keys")
public class CardKey {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "card_code", nullable = false, unique = true)
    private String cardCode;

    @Column(name = "batch_no", nullable = false)
    private String batchNo;

    @Column(name = "plan_id", nullable = false)
    private Long planId;

    @Column(name = "agent_code", nullable = false)
    private String agentCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CardKeyStatus status;

    @Column(name = "last_task_no")
    private String lastTaskNo;

    @Column(name = "remark")
    private String remark;

    @Column(name = "used_at")
    private String usedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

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

    public String getCardCode() {
        return cardCode;
    }

    public void setCardCode(String cardCode) {
        this.cardCode = cardCode;
    }

    public String getBatchNo() {
        return batchNo;
    }

    public void setBatchNo(String batchNo) {
        this.batchNo = batchNo;
    }

    public Long getPlanId() {
        return planId;
    }

    public void setPlanId(Long planId) {
        this.planId = planId;
    }

    public String getAgentCode() {
        return agentCode;
    }

    public void setAgentCode(String agentCode) {
        this.agentCode = agentCode;
    }

    public CardKeyStatus getStatus() {
        return status;
    }

    public void setStatus(CardKeyStatus status) {
        this.status = status;
    }

    public String getLastTaskNo() {
        return lastTaskNo;
    }

    public void setLastTaskNo(String lastTaskNo) {
        this.lastTaskNo = lastTaskNo;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public String getUsedAt() {
        return usedAt;
    }

    public void setUsedAt(String usedAt) {
        this.usedAt = usedAt;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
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
