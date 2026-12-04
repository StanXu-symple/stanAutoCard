package com.stanautocard.model.enums;

/**
 * 代充任务单生命周期状态枚举。
 */
public enum RechargeTaskStatus {

    /**
     * 已创建任务单，正在等待异步工作线程调度。
     */
    PENDING("排队等待中"),

    /**
     * Agent 正在执行多阶段核验与上游充值流程。
     */
    PROCESSING("代充执行中"),

    /**
     * 代充流程全部完成，会员权益已到账。
     */
    SUCCESS("充值成功"),

    /**
     * 代充流程因凭据或上游异常失败（关联卡密已回退为可重试状态）。
     */
    FAILED("充值失败");

    /**
     * 任务状态中文标签。
     */
    private final String label;

    RechargeTaskStatus(String label) {
        this.label = label;
    }

    /**
     * 获取任务状态中文标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
