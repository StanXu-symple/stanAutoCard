package com.stanautocard.constant;

/**
 * 代充执行流水线标准阶段编码、中文标题与进度百分比常量类。
 */
public final class AgentStepConstants {

    private AgentStepConstants() {
    }

    /**
     * 阶段 1 编码：卡密锁定与套餐匹配核验。
     */
    public static final String STEP_CODE_VERIFY_CARD = "VERIFY_CARD";

    /**
     * 阶段 1 标题。
     */
    public static final String STEP_TITLE_VERIFY_CARD = "卡密锁定与套餐档位核验";

    /**
     * 阶段 1 完成进度百分比。
     */
    public static final int PROGRESS_VERIFY_CARD = 25;

    /**
     * 阶段 2 编码：账号凭据解析与订阅资格检测。
     */
    public static final String STEP_CODE_CHECK_ELIGIBILITY = "CHECK_ELIGIBILITY";

    /**
     * 阶段 2 标题。
     */
    public static final String STEP_TITLE_CHECK_ELIGIBILITY = "账号凭据解析与订阅资格预检";

    /**
     * 阶段 2 完成进度百分比。
     */
    public static final int PROGRESS_CHECK_ELIGIBILITY = 55;

    /**
     * 阶段 3 编码：提交官方代充通道开通请求。
     */
    public static final String STEP_CODE_SUBMIT_UPSTREAM = "SUBMIT_UPSTREAM";

    /**
     * 阶段 3 标题。
     */
    public static final String STEP_TITLE_SUBMIT_UPSTREAM = "提交官方代充通道开通请求";

    /**
     * 阶段 3 完成进度百分比。
     */
    public static final int PROGRESS_SUBMIT_UPSTREAM = 85;

    /**
     * 阶段 4 编码：会员权益到账确认与卡密核销归档。
     */
    public static final String STEP_CODE_FINALIZE = "FINALIZE";

    /**
     * 阶段 4 标题。
     */
    public static final String STEP_TITLE_FINALIZE = "会员权益到账确认与核销归档";

    /**
     * 阶段 4 完成进度百分比（100%）。
     */
    public static final int PROGRESS_COMPLETED = 100;

    /**
     * 初始排队进度百分比。
     */
    public static final int PROGRESS_INIT = 5;
}
