package com.stanautocard.constant;

/**
 * 日期时间格式与默认时区常量类。
 */
public final class DateTimeConstants {

    private DateTimeConstants() {
    }

    /**
     * 默认系统业务时区。
     */
    public static final String DEFAULT_TIME_ZONE = "Asia/Shanghai";

    /**
     * 面向界面与日志的标准日期时间格式。
     */
    public static final String STANDARD_DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * 用于构造批次号、任务单号与导出文件名的紧凑时间戳格式。
     */
    public static final String COMPACT_TIMESTAMP_PATTERN = "yyyyMMddHHmmss";

    /**
     * 按日统计日期格式。
     */
    public static final String DATE_ONLY_PATTERN = "yyyy-MM-dd";
}
