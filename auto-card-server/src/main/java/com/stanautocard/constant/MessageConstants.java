package com.stanautocard.constant;

/**
 * 全站面向用户的提示文案与业务异常消息常量类。
 * 严禁在业务代码、控制器与拦截器中硬编码错误提示字符串。
 */
public final class MessageConstants {

    private MessageConstants() {
    }

    // ==================== 通用响应与全局异常文案 ====================

    /**
     * 通用操作成功提示。
     */
    public static final String SUCCESS_OK = "操作成功";

    /**
     * 请求参数校验未通过默认提示。
     */
    public static final String ERR_VALIDATION_FAILED = "请求参数不合法，请检查输入项";

    /**
     * 服务端未知异常兜底提示。
     */
    public static final String ERR_INTERNAL_SERVER = "系统处理繁忙，请稍后重试";

    /**
     * 网关区域隔离拦截提示（在公共端口尝试请求管理后台或回调接口时返回）。
     */
    public static final String ERR_GATEWAY_ZONE_DENIED = "当前端口仅开放公共门户服务，禁止访问管理或回调接口";

    /**
     * 网关区域反向隔离拦截提示（在管理后台专用端口尝试请求公共门户或代充接口时返回）。
     */
    public static final String ERR_ADMIN_ZONE_PUBLIC_API_DENIED = "当前端口为管理与回调专用端口，禁止访问公共门户或代充接口";

    // ==================== 管理员鉴权与密码安全文案 ====================

    /**
     * 未登录或未携带有效令牌提示。
     */
    public static final String ERR_ADMIN_UNAUTHORIZED = "登录会话已过期或未授权，请重新登录管理后台";

    /**
     * 账号或密码错误提示。
     */
    public static final String ERR_ADMIN_BAD_CREDENTIALS = "管理员账号或密码错误";

    /**
     * 首次登录未完成强制改密前拦截其他管理操作提示。
     */
    public static final String ERR_MUST_CHANGE_INITIAL_PWD = "首次登录安全策略生效：请先修改初始管理员密码后再执行后台操作";

    /**
     * 原密码校验不通过提示。
     */
    public static final String ERR_OLD_PASSWORD_MISMATCH = "当前旧密码输入不正确";

    /**
     * 新密码长度不足提示。
     */
    public static final String ERR_NEW_PASSWORD_TOO_SHORT = "新密码长度不能少于 12 位字符";

    /**
     * 新密码命中弱口令黑名单提示。
     */
    public static final String ERR_NEW_PASSWORD_WEAK = "禁止使用公开弱口令作为管理员密码，请更换高强度组合";

    /**
     * 新密码与旧密码完全一致提示。
     */
    public static final String ERR_NEW_PASSWORD_SAME = "新密码不能与当前旧密码相同";

    /**
     * 密码修改成功提示。
     */
    public static final String MSG_PASSWORD_CHANGED = "管理员密码修改成功";

    // ==================== 卡密验证、批量查询与代充核销文案 ====================

    /**
     * 充值码为空提示。
     */
    public static final String ERR_CARD_CODE_BLANK = "请输入您的充值卡密";

    /**
     * 充值码不存在提示。
     */
    public static final String ERR_CARD_NOT_FOUND = "未查询到该充值卡密，请核对是否粘贴完整";

    /**
     * 卡密已被核销提示。
     */
    public static final String ERR_CARD_ALREADY_USED = "该充值卡密已于 %s 完成核销，不可重复使用";

    /**
     * 卡密正在充值处理中提示。
     */
    public static final String ERR_CARD_RECHARGING_LOCKED = "该充值卡密正在执行代充任务（单号：%s），请在进度页查看结果，切勿重复提交";

    /**
     * 卡密已被冻结提示。
     */
    public static final String ERR_CARD_DISABLED = "该充值卡密已被冻结停用，如有疑问请联系客服";

    /**
     * 卡密归属业务与当前页面不一致提示模板。
     */
    public static final String ERR_CARD_AGENT_MISMATCH = "该卡密归属于 [%s] 业务，请切换至对应代充页面后再核销";

    /**
     * 卡密关联的 Agent 模块已被管理员临时关闭提示。
     */
    public static final String ERR_AGENT_DISABLED = "当前代充通道（%s）正在维护升级中，暂不接受核销请求，您的卡密保持完好可用";

    /**
     * 卡密验证通过提示。
     */
    public static final String MSG_CARD_VERIFIED_OK = "卡密验证通过，已匹配套餐：%s";

    /**
     * 凭据预检通过提示。
     */
    public static final String MSG_CREDENTIAL_VALIDATED_OK = "目标账号凭据格式预检通过，可以发起代充";

    /**
     * 批量查询卡密为空提示。
     */
    public static final String ERR_BATCH_QUERY_EMPTY = "请至少输入 1 个需要查询的卡密";

    /**
     * 批量查询卡密超出上限提示。
     */
    public static final String ERR_BATCH_QUERY_LIMIT = "单次批量查询最多支持 100 个卡密，请分批查询";

    /**
     * 批量查询中不存在的卡密状态说明。
     */
    public static final String LABEL_CARD_NOT_EXIST = "卡密不存在";

    /**
     * 代充任务单不存在提示。
     */
    public static final String ERR_TASK_NOT_FOUND = "未找到对应的代充任务记录";

    /**
     * 代充任务启动初始阶段描述文案。
     */
    public static final String MSG_TASK_QUEUED = "卡密已安全锁定，正在调度代充工作引擎...";

    /**
     * 代充第一阶段完成说明模板。
     */
    public static final String MSG_STAGE_CARD_LOCKED = "充值码校验通过，绑定套餐档位 [%s]";

    /**
     * 代充失败时防吞卡安全承诺后缀说明。
     */
    public static final String MSG_CARD_KEPT_SAFE_SUFFIX = "（卡密额度未扣除，修正凭据后可重新提交）";

    // ==================== 管理后台套餐、库存与回调管理文案 ====================

    /**
     * 套餐不存在提示。
     */
    public static final String ERR_PLAN_NOT_FOUND = "指定的代充套餐档位不存在";

    /**
     * 套餐下仍有关联卡密禁止直接物理删除提示。
     */
    public static final String ERR_PLAN_HAS_CARDS = "该套餐下已关联 %d 张卡密记录，为保障审计完整性请使用下架功能而非删除";

    /**
     * 生成卡密数量超限提示。
     */
    public static final String ERR_GENERATE_COUNT_RANGE = "单次生成卡密数量须在 1 至 500 张之间";

    /**
     * 导入卡密内容为空提示。
     */
    public static final String ERR_IMPORT_EMPTY = "未解析到有效的待导入卡密内容";

    /**
     * 导入卡密数量超限提示。
     */
    public static final String ERR_IMPORT_LIMIT = "单次批量导入最多支持 1000 张卡密";

    /**
     * 已核销完成的卡密禁止修改状态或删除提示。
     */
    public static final String ERR_USED_CARD_IMMUTABLE = "已核销完成的卡密属于历史财务凭据，禁止修改状态或删除";

    /**
     * 正在执行中的卡密禁止直接删除提示。
     */
    public static final String ERR_RECHARGING_CARD_IMMUTABLE = "该卡密当前正处于充值执行中，禁止直接删除";

    /**
     * 仅失败或异常卡住的任务允许重置卡密提示。
     */
    public static final String ERR_TASK_CANNOT_RESET = "当前任务已完成核销，不支持重置卡密";

    /**
     * 上游回调验签失败提示。
     */
    public static final String ERR_CALLBACK_SIGNATURE_INVALID = "上游异步回调密钥校验不通过";

    /**
     * 加解密初始化或解密失败异常提示。
     */
    public static final String ERR_CRYPTO_OPERATION = "敏感配置加解密处理失败，请检查 SECRET_ENCRYPTION_KEY 是否保持一致";

    // ==================== 代充类型动态管理校验文案 ====================

    /**
     * 代充类型编码格式不合法提示。
     */
    public static final String ERR_AGENT_CODE_INVALID = "代充类型编码格式不合法（请使用 2~32 位小写字母、数字、下划线或连字符，如 claude）";

    /**
     * 代充类型编码已存在冲突提示模板。
     */
    public static final String ERR_AGENT_CODE_DUPLICATE = "代充类型编码 [%s] 已存在，请更换其他编码";

    /**
     * 代充类型跳转路由格式不合法提示。
     */
    public static final String ERR_ROUTE_PATH_INVALID = "跳转路由须以 / 开头（如 /recharge/claude）或为完整的 http(s):// 外部链接，且不能占用系统保留路径";

    /**
     * 代充类型跳转路由与其他业务冲突提示模板。
     */
    public static final String ERR_ROUTE_PATH_CONFLICT = "跳转路由 [%s] 已被代充类型 [%s] 占用，请设置不同的路由路径";

    /**
     * 内置代充模块禁止物理删除提示。
     */
    public static final String ERR_BUILTIN_AGENT_CANNOT_DELETE = "系统内置代充模块不支持物理删除；若需隐藏入口请直接关闭「启用开关」";

    /**
     * 代充类型下仍有关联套餐或卡密禁止物理删除提示模板。
     */
    public static final String ERR_AGENT_HAS_PLANS_OR_CARDS = "该代充类型已关联 %d 个套餐或 %d 张卡密，为保护历史数据请使用关闭入口功能而非删除";
}
