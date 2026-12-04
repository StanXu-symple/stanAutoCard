package com.stanautocard.constant;

/**
 * 卡密生成编码、批量查询阈值、任务单号与异步线程池常量类。
 */
public final class CardTaskConstants {

    private CardTaskConstants() {
    }

    /**
     * 卡密随机字符表（剔除易混淆字符 0/O/1/I/L）。
     */
    public static final String CARD_ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";

    /**
     * 默认卡密前缀（未指定自定义前缀时兜底使用）。
     */
    public static final String DEFAULT_CARD_PREFIX = "SAC";

    /**
     * 卡密分组段数（不含业务前缀，如 GMN-XXXX-XXXX-XXXX 共 3 段随机码）。
     */
    public static final int CARD_SEGMENT_COUNT = 3;

    /**
     * 每段随机字符长度。
     */
    public static final int CARD_SEGMENT_LENGTH = 4;

    /**
     * 卡密分段连接符。
     */
    public static final String CARD_SEGMENT_HYPHEN = "-";

    /**
     * 单次批量生成卡密最小数量。
     */
    public static final int MIN_GENERATE_COUNT = 1;

    /**
     * 单次批量生成卡密最大数量上限。
     */
    public static final int MAX_GENERATE_COUNT = 500;

    /**
     * 单次批量导入卡密最大行数上限。
     */
    public static final int MAX_IMPORT_COUNT = 1000;

    /**
     * 前台公共批量查询卡密状态单次最大允许条数（对标参考站最多 100 个）。
     */
    public static final int MAX_PUBLIC_BATCH_QUERY_SIZE = 100;

    /**
     * 卡密最小合法长度。
     */
    public static final int MIN_CARD_CODE_LENGTH = 6;

    /**
     * 卡密最大允许字符长度。
     */
    public static final int MAX_CARD_CODE_LENGTH = 64;

    /**
     * 卡密生成批次号前缀。
     */
    public static final String BATCH_NO_PREFIX = "BAT";

    /**
     * 代充执行任务单号前缀。
     */
    public static final String TASK_NO_PREFIX = "TSK";

    /**
     * 任务单号尾部随机后缀位数。
     */
    public static final int TASK_NO_RANDOM_LEN = 6;

    /**
     * 默认分页页码（从 0 开始）。
     */
    public static final int DEFAULT_PAGE_INDEX = 0;

    /**
     * 默认分页每页条数。
     */
    public static final int DEFAULT_PAGE_SIZE = 20;

    /**
     * 分页最大每页条数保护阈值。
     */
    public static final int MAX_PAGE_SIZE = 200;

    /**
     * 代充异步执行线程池 Bean 名称。
     */
    public static final String RECHARGE_EXECUTOR_BEAN = "rechargeWorkflowExecutor";

    /**
     * 代充异步执行线程名前缀。
     */
    public static final String RECHARGE_THREAD_NAME_PREFIX = "stan-agent-worker-";

    /**
     * 代充异步线程池核心线程数。
     */
    public static final int EXECUTOR_CORE_POOL_SIZE = 4;

    /**
     * 代充异步线程池最大线程数。
     */
    public static final int EXECUTOR_MAX_POOL_SIZE = 12;

    /**
     * 代充异步线程池有界队列容量。
     */
    public static final int EXECUTOR_QUEUE_CAPACITY = 200;

    /**
     * 代充异步线程池优雅停机最长等待秒数。
     */
    public static final int EXECUTOR_AWAIT_TERMINATION_SECONDS = 15;

    /**
     * 默认排序权重值。
     */
    public static final int DEFAULT_SORT_ORDER = 10;

    /**
     * 自定义卡密前缀最大允许长度。
     */
    public static final int MAX_PREFIX_LENGTH = 6;

    /**
     * 批次号随机后缀长度。
     */
    public static final int BATCH_NO_RANDOM_LEN = 4;

    /**
     * 批量导入卡密分隔符正则表达式。
     */
    public static final String IMPORT_SPLIT_REGEX = "[\\r\\n,;]+";

    /**
     * 空 JSON 数组默认字面量。
     */
    public static final String EMPTY_JSON_ARRAY = "[]";

    /**
     * 代充类型唯一编码合法性正则（小写字母或数字开头，长度 2~32 位，仅限小写字母、数字、中划线与下划线）。
     */
    public static final String AGENT_CODE_PATTERN = "^[a-z0-9][a-z0-9_-]{1,31}$";

    /**
     * 外部跳转 URL 协议前缀（HTTP）。
     */
    public static final String HTTP_SCHEME_PREFIX = "http://";

    /**
     * 外部跳转 URL 协议前缀（HTTPS）。
     */
    public static final String HTTPS_SCHEME_PREFIX = "https://";

    /**
     * 动态代充类型默认预计耗时文案。
     */
    public static final String DEFAULT_DYNAMIC_DURATION = "通常 2-5 分钟自动完成开通";

    /**
     * 动态代充类型默认「如何充值」文案。
     */
    public static final String DEFAULT_DYNAMIC_HOW_TO_RECHARGE = "无需提供账号密码，粘贴一次性授权凭据即可通过官方正规通道自动完成开通。";

    /**
     * 动态代充类型默认「如何获取凭据」文案。
     */
    public static final String DEFAULT_DYNAMIC_HOW_TO_GET_TOKEN = "点击取号页面链接登录对应官方账号，将返回的授权 Token 或 Session 完整复制粘贴至下方输入框。";
}
