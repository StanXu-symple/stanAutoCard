package com.stanautocard.repository;

import com.stanautocard.model.entity.AgentChannelConfig;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 代充 Agent 通道配置 JPA 仓储接口。
 */
public interface AgentChannelConfigRepository extends JpaRepository<AgentChannelConfig, String> {
}
