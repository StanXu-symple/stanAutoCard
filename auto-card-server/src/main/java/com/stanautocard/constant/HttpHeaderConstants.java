package com.stanautocard.constant;

/**
 * HTTP 请求/响应头、网关区域头与通用协议常量类。
 */
public final class HttpHeaderConstants {

    private HttpHeaderConstants() {
    }

    /**
     * 标准身份认证请求头名称。
     */
    public static final String AUTHORIZATION = "Authorization";

    /**
     * Bearer 令牌前缀。
     */
    public static final String BEARER_PREFIX = "Bearer ";

    /**
     * 双端口 Nginx 注入的受信任网关区域请求头名称。
     */
    public static final String GATEWAY_ZONE_HEADER = "X-Stan-Gateway-Zone";

    /**
     * 上游异步回调安全密钥请求头名称。
     */
    public static final String CALLBACK_SECRET_HEADER = "X-Agent-Callback-Secret";

    /**
     * 请求上下文属性键：当前已认证管理员用户名。
     */
    public static final String ATTR_AUTHENTICATED_ADMIN = "authenticatedAdminUsername";

    /**
     * 文件导出响应头名称。
     */
    public static final String CONTENT_DISPOSITION = "Content-Disposition";

    /**
     * 卡密纯文本导出附件头模板。
     */
    public static final String EXPORT_ATTACHMENT_TEMPLATE = "attachment; filename=\"cards-%s.txt\"";

    /**
     * 纯文本 UTF-8 响应类型。
     */
    public static final String TEXT_PLAIN_UTF8 = "text/plain;charset=UTF-8";

    /**
     * 统一成功业务响应码。
     */
    public static final int CODE_SUCCESS = 0;

    /**
     * 通用客户端参数或业务规则拒绝响应码。
     */
    public static final int CODE_BAD_REQUEST = 400;

    /**
     * 未登录或令牌失效响应码。
     */
    public static final int CODE_UNAUTHORIZED = 401;

    /**
     * 权限不足或网关区域越界禁止响应码。
     */
    public static final int CODE_FORBIDDEN = 403;

    /**
     * 资源不存在响应码。
     */
    public static final int CODE_NOT_FOUND = 404;

    /**
     * 服务端未预期错误响应码。
     */
    public static final int CODE_INTERNAL_ERROR = 500;

    /**
     * 健康探针状态键名。
     */
    public static final String HEALTH_KEY_STATUS = "status";

    /**
     * 健康探针时间键名。
     */
    public static final String HEALTH_KEY_TIMESTAMP = "timestamp";

    /**
     * 健康探针正常状态值。
     */
    public static final String HEALTH_STATUS_UP = "UP";
}
