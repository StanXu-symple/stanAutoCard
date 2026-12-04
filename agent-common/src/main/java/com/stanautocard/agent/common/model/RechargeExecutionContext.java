package com.stanautocard.agent.common.model;

import java.util.Map;
import java.util.function.Consumer;

/**
 * 单次代充流程执行上下文。
 *
 * @param taskNo        系统生成的全局唯一任务单号
 * @param cardCode      本次核销的卡密编码
 * @param tierCode      套餐对应的上游档位编码
 * @param planName      套餐中文名称
 * @param credentials   用户提交的动态凭据键值表
 * @param runtimeConfig 当前 Agent 通道运行时配置快照
 * @param stepListener  阶段进度实时回调监听器（由主服务持久化最新阶段轨迹）
 */
public record RechargeExecutionContext(
        String taskNo,
        String cardCode,
        String tierCode,
        String planName,
        Map<String, String> credentials,
        AgentRuntimeConfig runtimeConfig,
        Consumer<RechargeStepUpdate> stepListener
) {

    /**
     * 安全触发阶段进度回调通知。
     *
     * @param update 阶段进度快照
     */
    public void publishStep(RechargeStepUpdate update) {
        if (stepListener != null && update != null) {
            stepListener.accept(update);
        }
    }
}
