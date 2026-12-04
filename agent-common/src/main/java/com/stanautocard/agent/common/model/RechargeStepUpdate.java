package com.stanautocard.agent.common.model;

import com.stanautocard.model.enums.AgentStageStatus;

/**
 * 代充流水线单步阶段状态更新通知对象。
 *
 * @param stepCode        阶段唯一编码
 * @param stepTitle       阶段中文标题
 * @param status          阶段当前状态
 * @param progressPercent 当前整体任务完成百分比（0-100）
 * @param detailMessage   阶段明细日志说明
 */
public record RechargeStepUpdate(
        String stepCode,
        String stepTitle,
        AgentStageStatus status,
        int progressPercent,
        String detailMessage
) {
}
