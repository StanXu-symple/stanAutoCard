package com.stanautocard.agent.common.model;

/**
 * 上游异步回调通知标准解析载荷。
 *
 * @param taskNo          关联的本系统代充任务单号
 * @param success         上游最终是否开通成功
 * @param upstreamOrderId 上游流水单号
 * @param message         回调附带说明或失败原因
 */
public record AgentCallbackPayload(
        String taskNo,
        boolean success,
        String upstreamOrderId,
        String message
) {
}
