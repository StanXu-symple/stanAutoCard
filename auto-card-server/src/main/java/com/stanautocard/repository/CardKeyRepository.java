package com.stanautocard.repository;

import com.stanautocard.model.entity.CardKey;
import com.stanautocard.model.enums.CardKeyStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 充值卡密库存 JPA 仓储接口，支持动态组合条件筛选。
 */
public interface CardKeyRepository extends JpaRepository<CardKey, Long>, JpaSpecificationExecutor<CardKey> {

    /**
     * 按卡密编码精确查询。
     */
    Optional<CardKey> findByCardCode(String cardCode);

    /**
     * 批量按卡密编码集合查询。
     */
    List<CardKey> findByCardCodeIn(Collection<String> cardCodes);

    /**
     * 判断卡密编码是否已存在。
     */
    boolean existsByCardCode(String cardCode);

    /**
     * 统计指定套餐下关联的卡密数量。
     */
    long countByPlanId(Long planId);

    /**
     * 统计指定代充类型下关联的卡密数量。
     */
    long countByAgentCode(String agentCode);

    /**
     * 按卡密状态统计库存数量。
     */
    long countByStatus(CardKeyStatus status);

    /**
     * 统计某日核销完成的卡密数量（按 usedAt 前缀匹配）。
     */
    long countByStatusAndUsedAtStartingWith(CardKeyStatus status, String datePrefix);
}
