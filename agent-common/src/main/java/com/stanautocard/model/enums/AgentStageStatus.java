package com.stanautocard.model.enums;

/**
 * 代充流水线单步阶段执行状态枚举。
 */
public enum AgentStageStatus {

    /**
     * 阶段排队等待执行。
     */
    WAITING("等待执行"),

    /**
     * 阶段正在执行中。
     */
    RUNNING("执行中"),

    /**
     * 阶段执行成功。
     */
    COMPLETED("已完成"),

    /**
     * 阶段执行失败。
     */
    FAILED("执行失败");

    /**
     * 阶段状态中文标签。
     */
    private final String label;

    AgentStageStatus(String label) {
        this.label = label;
    }

    /**
     * 获取阶段状态中文标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
