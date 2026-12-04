package com.stanautocard.agent.common.model;

import com.stanautocard.model.enums.AgentDriverMode;

/**
 * 主服务传递给具体 Agent 模块的运行时通道配置快照。
 * 将数据库持久化配置与具体 Agent 模块解耦，使子模块无需依赖数据库层。
 *
 * @param driverMode         当前启用的驱动模式（沙箱模拟 / 远程 HTTP）
 * @param upstreamApiUrl     远程 HTTP 上游代充接口地址
 * @param upstreamApiKey     已解密的远程上游鉴权密钥
 * @param tokenGuideUrl      面向用户展示的取号页面地址
 * @param timeoutSeconds     上游调用超时秒数
 * @param sandboxStepDelayMs 沙箱模拟每步停顿毫秒数
 */
public record AgentRuntimeConfig(
        AgentDriverMode driverMode,
        String upstreamApiUrl,
        String upstreamApiKey,
        String tokenGuideUrl,
        int timeoutSeconds,
        long sandboxStepDelayMs
) {
}
