package com.stanautocard.repository;

import com.stanautocard.model.entity.RechargeTask;
import com.stanautocard.model.enums.RechargeTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/**
 * 代充执行任务审计 JPA 仓储接口。
 */
public interface RechargeTaskRepository extends JpaRepository<RechargeTask, Long>, JpaSpecificationExecutor<RechargeTask> {

    /**
     * 按唯一任务单号查询。
     */
    Optional<RechargeTask> findByTaskNo(String taskNo);

    /**
     * 按任务状态统计数量。
     */
    long countByStatus(RechargeTaskStatus status);

    /**
     * 统计今日指定状态的任务数量。
     */
    long countByStatusAndCreatedAtStartingWith(RechargeTaskStatus status, String datePrefix);
}
