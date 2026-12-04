package com.stanautocard.service;

import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.constant.SecurityConstants;
import com.stanautocard.exception.BusinessException;
import com.stanautocard.model.dto.AdminDtos;
import com.stanautocard.model.entity.AdminAccount;
import com.stanautocard.model.enums.CardKeyStatus;
import com.stanautocard.model.enums.RechargeTaskStatus;
import com.stanautocard.repository.AdminAccountRepository;
import com.stanautocard.repository.CardKeyRepository;
import com.stanautocard.repository.RechargeTaskRepository;
import com.stanautocard.security.AdminTokenService;
import com.stanautocard.util.TimeFormatUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * 管理后台身份认证、密码安全修改与运营仪表盘统计服务。
 */
@Service
public class AdminAuthAndDashboardService {

    private final AdminAccountRepository adminRepository;
    private final CardKeyRepository cardKeyRepository;
    private final RechargeTaskRepository taskRepository;
    private final PortalSettingService portalSettingService;
    private final PasswordEncoder passwordEncoder;
    private final AdminTokenService tokenService;

    public AdminAuthAndDashboardService(
            AdminAccountRepository adminRepository,
            CardKeyRepository cardKeyRepository,
            RechargeTaskRepository taskRepository,
            PortalSettingService portalSettingService,
            PasswordEncoder passwordEncoder,
            AdminTokenService tokenService
    ) {
        this.adminRepository = adminRepository;
        this.cardKeyRepository = cardKeyRepository;
        this.taskRepository = taskRepository;
        this.portalSettingService = portalSettingService;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
    }

    /**
     * 验证管理员账号密码并签发访问令牌。
     */
    @Transactional(readOnly = true)
    public AdminDtos.LoginResponse login(AdminDtos.LoginRequest req) {
        AdminAccount account = adminRepository.findByUsername(req.username().trim())
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_UNAUTHORIZED,
                        MessageConstants.ERR_ADMIN_BAD_CREDENTIALS
                ));

        if (!passwordEncoder.matches(req.password(), account.getPasswordHash())) {
            throw new BusinessException(
                    HttpHeaderConstants.CODE_UNAUTHORIZED,
                    MessageConstants.ERR_ADMIN_BAD_CREDENTIALS
            );
        }

        String token = tokenService.issueToken(account.getUsername(), account.getTokenVersion());
        return new AdminDtos.LoginResponse(
                token,
                account.getUsername(),
                account.isMustChangePassword(),
                SecurityConstants.TOKEN_TTL_SECONDS
        );
    }

    /**
     * 获取当前已登录管理员信息与强制改密状态。
     */
    @Transactional(readOnly = true)
    public AdminDtos.AdminProfileResponse getProfile(String username) {
        AdminAccount account = adminRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_UNAUTHORIZED,
                        MessageConstants.ERR_ADMIN_UNAUTHORIZED
                ));
        return new AdminDtos.AdminProfileResponse(account.getUsername(), account.isMustChangePassword());
    }

    /**
     * 修改管理员登录密码：校验旧密码、强制 12 位以上长度、拦截弱口令并递增令牌版本号签发新令牌。
     */
    @Transactional
    public AdminDtos.LoginResponse changePassword(String username, AdminDtos.ChangePasswordRequest req) {
        AdminAccount account = adminRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(
                        HttpHeaderConstants.CODE_UNAUTHORIZED,
                        MessageConstants.ERR_ADMIN_UNAUTHORIZED
                ));

        if (!passwordEncoder.matches(req.oldPassword(), account.getPasswordHash())) {
            throw new BusinessException(MessageConstants.ERR_OLD_PASSWORD_MISMATCH);
        }

        String newPwd = req.newPassword();
        if (newPwd.length() < SecurityConstants.MIN_ADMIN_PASSWORD_LENGTH
                || newPwd.length() > SecurityConstants.MAX_ADMIN_PASSWORD_LENGTH) {
            throw new BusinessException(MessageConstants.ERR_NEW_PASSWORD_TOO_SHORT);
        }
        if (SecurityConstants.FORBIDDEN_WEAK_PASSWORDS.contains(newPwd.toLowerCase(Locale.ROOT))) {
            throw new BusinessException(MessageConstants.ERR_NEW_PASSWORD_WEAK);
        }
        if (req.oldPassword().equals(newPwd)) {
            throw new BusinessException(MessageConstants.ERR_NEW_PASSWORD_SAME);
        }

        int nextVersion = account.getTokenVersion() + 1;
        account.setPasswordHash(passwordEncoder.encode(newPwd));
        account.setMustChangePassword(false);
        account.setTokenVersion(nextVersion);
        account.setUpdatedAt(TimeFormatUtils.nowStandard());
        adminRepository.save(account);

        String refreshedToken = tokenService.issueToken(account.getUsername(), nextVersion);
        return new AdminDtos.LoginResponse(
                refreshedToken,
                account.getUsername(),
                false,
                SecurityConstants.TOKEN_TTL_SECONDS
        );
    }

    /**
     * 汇总管理后台仪表盘核心卡密库存、代充任务与各 Agent 通道健康指标。
     */
    @Transactional(readOnly = true)
    public AdminDtos.DashboardSummaryResponse getDashboardSummary() {
        String today = TimeFormatUtils.todayPrefix();
        long totalCards = cardKeyRepository.count();
        long unusedCards = cardKeyRepository.countByStatus(CardKeyStatus.UNUSED);
        long rechargingCards = cardKeyRepository.countByStatus(CardKeyStatus.RECHARGING);
        long usedCards = cardKeyRepository.countByStatus(CardKeyStatus.USED);
        long failedCards = cardKeyRepository.countByStatus(CardKeyStatus.FAILED);
        long disabledCards = cardKeyRepository.countByStatus(CardKeyStatus.DISABLED);
        long todayUsedCards = cardKeyRepository.countByStatusAndUsedAtStartingWith(CardKeyStatus.USED, today);

        long totalTasks = taskRepository.count();
        long processingTasks = taskRepository.countByStatus(RechargeTaskStatus.PROCESSING)
                + taskRepository.countByStatus(RechargeTaskStatus.PENDING);
        long successTasks = taskRepository.countByStatus(RechargeTaskStatus.SUCCESS);
        long failedTasks = taskRepository.countByStatus(RechargeTaskStatus.FAILED);
        long todaySuccessTasks = taskRepository.countByStatusAndCreatedAtStartingWith(RechargeTaskStatus.SUCCESS, today);

        List<AdminDtos.AgentStatusBrief> agentBriefs = portalSettingService.listAdminAgentConfigs()
                .stream()
                .map(cfg -> new AdminDtos.AgentStatusBrief(
                        cfg.agentCode(),
                        cfg.agentName(),
                        cfg.routePath(),
                        cfg.builtin(),
                        cfg.enabled(),
                        cfg.driverMode().name(),
                        cfg.driverModeLabel(),
                        cfg.healthy(),
                        cfg.healthDetail()
                ))
                .toList();

        return new AdminDtos.DashboardSummaryResponse(
                totalCards,
                unusedCards,
                rechargingCards,
                usedCards,
                failedCards,
                disabledCards,
                todayUsedCards,
                totalTasks,
                processingTasks,
                successTasks,
                failedTasks,
                todaySuccessTasks,
                agentBriefs
        );
    }
}
