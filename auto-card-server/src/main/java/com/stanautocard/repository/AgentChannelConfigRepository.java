package com.stanautocard.repository;

import com.stanautocard.model.entity.AgentChannelConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * 代充类型与 Agent 通道配置 JPA 仓储接口。
 */
public interface AgentChannelConfigRepository extends JpaRepository<AgentChannelConfig, String> {

    /**
     * 按排序权重与编码升序查询全部代充类型配置。
     */
    List<AgentChannelConfig> findAllByOrderBySortOrderAscAgentCodeAsc();

    /**
     * 按跳转路由精确匹配查询代充类型配置。
     */
    Optional<AgentChannelConfig> findByRoutePath(String routePath);
}
