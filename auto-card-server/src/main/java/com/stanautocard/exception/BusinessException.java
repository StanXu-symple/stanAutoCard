package com.stanautocard.exception;

import com.stanautocard.constant.HttpHeaderConstants;

/**
 * 主服务统一受控业务异常。
 * 携带业务状态码与标准化中文提示消息，由全局异常处理器统一转换为 JSON 响应。
 */
public class BusinessException extends RuntimeException {

    private final int code;

    /**
     * 构造默认 400 状态码的业务异常。
     *
     * @param message 中文错误说明
     */
    public BusinessException(String message) {
        this(HttpHeaderConstants.CODE_BAD_REQUEST, message);
    }

    /**
     * 构造指定状态码的业务异常。
     *
     * @param code    业务与 HTTP 状态码
     * @param message 中文错误说明
     */
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 获取业务错误状态码。
     *
     * @return 错误码
     */
    public int getCode() {
        return code;
    }
}
