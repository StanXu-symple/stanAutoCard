package com.stanautocard.model.enums;

/**
 * 代充套餐档位上下架状态枚举。
 */
public enum PlanStatus {

    /**
     * 正常上架展示并允许绑定新卡密。
     */
    ACTIVE("上架中"),

    /**
     * 下架隐藏（不在前台门户套餐区展示，不影响历史已售卡密核销）。
     */
    OFFLINE("已下架");

    /**
     * 套餐状态中文标签。
     */
    private final String label;

    PlanStatus(String label) {
        this.label = label;
    }

    /**
     * 获取套餐状态中文标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }
}
