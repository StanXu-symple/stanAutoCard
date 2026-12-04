package com.stanautocard.repository;

import com.stanautocard.model.entity.SystemSetting;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 系统门户配置 JPA 仓储接口。
 */
public interface SystemSettingRepository extends JpaRepository<SystemSetting, String> {
}
