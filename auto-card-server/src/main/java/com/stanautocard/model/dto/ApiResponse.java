package com.stanautocard.model.dto;

import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;

/**
 * 统一 HTTP JSON 响应包装结构。
 *
 * @param code    业务状态码（0 表示成功）
 * @param message 状态说明文案
 * @param data    业务载荷对象
 * @param <T>     载荷泛型
 */
public record ApiResponse<T>(
        int code,
        String message,
        T data
) {

    /**
     * 构造带数据的成功响应。
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(HttpHeaderConstants.CODE_SUCCESS, MessageConstants.SUCCESS_OK, data);
    }

    /**
     * 构造自定义提示消息与数据的成功响应。
     */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(HttpHeaderConstants.CODE_SUCCESS, message, data);
    }

    /**
     * 构造错误响应。
     */
    public static <T> ApiResponse<T> error(int code, String message) {
        return new ApiResponse<>(code, message, null);
    }
}
