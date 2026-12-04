package com.stanautocard.config;

import com.stanautocard.constant.ApiRouteConstants;
import com.stanautocard.constant.CardTaskConstants;
import com.stanautocard.constant.SecurityConstants;
import com.stanautocard.security.AdminAuthInterceptor;
import com.stanautocard.security.GatewayZoneInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 主服务核心基础设施配置类：装配密码编码器、代充异步线程池与安全拦截链。
 */
@Configuration
public class AppConfig implements WebMvcConfigurer {

    private final GatewayZoneInterceptor gatewayZoneInterceptor;
    private final AdminAuthInterceptor adminAuthInterceptor;

    public AppConfig(GatewayZoneInterceptor gatewayZoneInterceptor, AdminAuthInterceptor adminAuthInterceptor) {
        this.gatewayZoneInterceptor = gatewayZoneInterceptor;
        this.adminAuthInterceptor = adminAuthInterceptor;
    }

    /**
     * 注册 BCrypt 密码哈希编码器。
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(SecurityConstants.BCRYPT_STRENGTH);
    }

    /**
     * 注册代充流程异步调度线程池，避免前台提交卡密核销时同步阻塞 HTTP 连接。
     */
    @Bean(name = CardTaskConstants.RECHARGE_EXECUTOR_BEAN)
    public TaskExecutor rechargeWorkflowExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(CardTaskConstants.EXECUTOR_CORE_POOL_SIZE);
        executor.setMaxPoolSize(CardTaskConstants.EXECUTOR_MAX_POOL_SIZE);
        executor.setQueueCapacity(CardTaskConstants.EXECUTOR_QUEUE_CAPACITY);
        executor.setThreadNamePrefix(CardTaskConstants.RECHARGE_THREAD_NAME_PREFIX);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(CardTaskConstants.EXECUTOR_AWAIT_TERMINATION_SECONDS);
        executor.initialize();
        return executor;
    }

    /**
     * 按顺序挂载双端口网关区域隔离拦截器与管理后台认证拦截器。
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(gatewayZoneInterceptor)
                .addPathPatterns(ApiRouteConstants.ALL_API_PATTERN)
                .order(1);
        registry.addInterceptor(adminAuthInterceptor)
                .addPathPatterns(ApiRouteConstants.ADMIN_INTERCEPT_PATTERN)
                .order(2);
    }
}
