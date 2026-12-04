package com.stanautocard.model.enums;

/**
 * 卡密库存全生命周期状态枚举。
 * 定义充值码从入库生成、执行核销到最终归档或失败重试的状态集合。
 */
public enum CardKeyStatus {

    /**
     * 未激活可用状态，允许用户验证并提交代充。
     */
    UNUSED("待激活", true),

    /**
     * 正在执行代充流程中（防并发重入锁定态）。
     */
    RECHARGING("充值执行中", false),

    /**
     * 已成功完成会员代充并归档核销。
     */
    USED("已核销完成", false),

    /**
     * 上次代充执行异常中断，未消耗卡密额度，允许修正凭据后再次提交。
     */
    FAILED("充值失败可重试", true),

    /**
     * 已被管理员人工冻结或作废，禁止核销。
     */
    DISABLED("已冻结作废", false);

    /**
     * 状态中文展示名称。
     */
    private final String label;

    /**
     * 当前状态是否允许发起核销与充值操作。
     */
    private final boolean redeemable;

    CardKeyStatus(String label, boolean redeemable) {
        this.label = label;
        this.redeemable = redeemable;
    }

    /**
     * 获取卡密状态中文标签。
     *
     * @return 中文标签
     */
    public String getLabel() {
        return label;
    }

    /**
     * 判断当前卡密状态是否允许验证并发起代充。
     *
     * @return true 表示可核销，false 表示不可核销
     */
    public boolean isRedeemable() {
        return redeemable;
    }
}
