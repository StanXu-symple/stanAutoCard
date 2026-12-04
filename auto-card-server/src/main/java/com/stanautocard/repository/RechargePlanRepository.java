package com.stanautocard.repository;

import com.stanautocard.model.entity.RechargePlan;
import com.stanautocard.model.enums.PlanStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 代充套餐档位 JPA 仓储接口。
 */
public interface RechargePlanRepository extends JpaRepository<RechargePlan, Long> {

    /**
     * 查询全部套餐并按排序权重与主键升序排列。
     */
    List<RechargePlan> findAllByOrderBySortOrderAscIdAsc();

    /**
     * 查询指定上架状态的套餐列表。
     */
    List<RechargePlan> findByStatusOrderBySortOrderAscIdAsc(PlanStatus status);

    /**
     * 查询指定 Agent 模块下处于指定状态的套餐列表。
     */
    List<RechargePlan> findByAgentCodeAndStatusOrderBySortOrderAscIdAsc(String agentCode, PlanStatus status);

    /**
     * 统计指定代充类型下关联的套餐数量。
     */
    long countByAgentCode(String agentCode);
}
