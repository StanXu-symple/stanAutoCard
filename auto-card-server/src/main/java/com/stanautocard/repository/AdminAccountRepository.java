package com.stanautocard.repository;

import com.stanautocard.model.entity.AdminAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 管理员账户 JPA 仓储接口。
 */
public interface AdminAccountRepository extends JpaRepository<AdminAccount, Long> {

    /**
     * 按登录账号名称精确查找管理员。
     *
     * @param username 登录用户名
     * @return 管理员记录
     */
    Optional<AdminAccount> findByUsername(String username);
}
