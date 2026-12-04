package com.stanautocard.agent.common.model;

/**
 * 代充 Agent 执行返回结果契约。
 * 支持同步直接返回终态，也支持远程上游受理后等待 Webhook 异步回调完结。
 *
 * @param success         是否成功（仅在 pendingCallback 为 false 时代表终态成功与否）
 * @param pendingCallback 是否处于已提交上游等待异步回调状态
 * @param upstreamOrderId 上游通道回执单号
 * @param message         执行结果说明或失败原因文案
 */
public record RechargeExecutionOutcome(
        boolean success,
        boolean pendingCallback,
        String upstreamOrderId,
        String message
) {

    /**
     * 构造立即充值成功的返回结果。
     *
     * @param upstreamOrderId 上游回执单号
     * @param message         成功说明
     * @return 成功结果对象
     */
    public static RechargeExecutionOutcome succeeded(String upstreamOrderId, String message) {
        return new RechargeExecutionOutcome(true, false, upstreamOrderId, message);
    }

    /**
     * 构造上游已受理、等待异步回调通知的中间态结果。
     *
     * @param upstreamOrderId 上游受理单号
     * @param message         等待回执说明
     * @return 等待回调结果对象
     */
    public static RechargeExecutionOutcome waitingCallback(String upstreamOrderId, String message) {
        return new RechargeExecutionOutcome(false, true, upstreamOrderId, message);
    }

    /**
     * 构造充值执行失败结果（触发主服务回退卡密状态以防吞卡）。
     *
     * @param message 失败原因文案
     * @return 失败结果对象
     */
    public static RechargeExecutionOutcome failed(String message) {
        return new RechargeExecutionOutcome(false, false, null, message);
    }
}
