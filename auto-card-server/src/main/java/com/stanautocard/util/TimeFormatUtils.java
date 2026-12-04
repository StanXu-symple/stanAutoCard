package com.stanautocard.util;

import com.stanautocard.constant.DateTimeConstants;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一时区日期时间格式化工具类。
 * 保证 SQLite 文本时间字段与单号时间戳统一采用标准时区格式。
 */
public final class TimeFormatUtils {

    private static final ZoneId ZONE_ID = ZoneId.of(DateTimeConstants.DEFAULT_TIME_ZONE);
    private static final DateTimeFormatter STANDARD_FORMATTER =
            DateTimeFormatter.ofPattern(DateTimeConstants.STANDARD_DATETIME_PATTERN);
    private static final DateTimeFormatter COMPACT_FORMATTER =
            DateTimeFormatter.ofPattern(DateTimeConstants.COMPACT_TIMESTAMP_PATTERN);
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern(DateTimeConstants.DATE_ONLY_PATTERN);

    private TimeFormatUtils() {
    }

    /**
     * 获取当前标准日期时间字符串（yyyy-MM-dd HH:mm:ss）。
     *
     * @return 标准时间字符串
     */
    public static String nowStandard() {
        return ZonedDateTime.now(ZONE_ID).format(STANDARD_FORMATTER);
    }

    /**
     * 获取当前紧凑型时间戳字符串（yyyyMMddHHmmss）。
     *
     * @return 紧凑时间字符串
     */
    public static String nowCompact() {
        return ZonedDateTime.now(ZONE_ID).format(COMPACT_FORMATTER);
    }

    /**
     * 获取当日日期前缀字符串（yyyy-MM-dd），用于按日统计仪表盘指标。
     *
     * @return 当日日期字符串
     */
    public static String todayPrefix() {
        return ZonedDateTime.now(ZONE_ID).format(DATE_FORMATTER);
    }
}
