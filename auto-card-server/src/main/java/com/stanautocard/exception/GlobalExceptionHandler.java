package com.stanautocard.exception;

import com.stanautocard.agent.common.exception.AgentExecutionException;
import com.stanautocard.constant.HttpHeaderConstants;
import com.stanautocard.constant.MessageConstants;
import com.stanautocard.model.dto.ApiResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局统一 REST 异常拦截处理器。
 * 将受控业务异常、Agent 异常、参数校验异常与未知异常统一封装为标准 ApiResponse。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * 处理主服务受控业务异常。
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        HttpStatus status = resolveHttpStatus(ex.getCode());
        return ResponseEntity.status(status).body(ApiResponse.error(ex.getCode(), ex.getMessage()));
    }

    /**
     * 处理各代充 Agent 模块抛出的凭据校验或通道异常。
     */
    @ExceptionHandler(AgentExecutionException.class)
    public ResponseEntity<ApiResponse<Void>> handleAgentException(AgentExecutionException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpHeaderConstants.CODE_BAD_REQUEST, ex.getMessage()));
    }

    /**
     * 处理 Jakarta Validation 请求体参数校验异常。
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException ex) {
        FieldError fieldError = ex.getBindingResult().getFieldError();
        String message = fieldError != null && fieldError.getDefaultMessage() != null
                ? fieldError.getDefaultMessage()
                : MessageConstants.ERR_VALIDATION_FAILED;
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiResponse.error(HttpHeaderConstants.CODE_BAD_REQUEST, message));
    }

    /**
     * 兜底拦截未预期系统异常，记录完整堆栈且不向前端泄露敏感内部信息。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleUnexpectedException(Exception ex) {
        log.error("服务端捕获未预期异常", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.error(HttpHeaderConstants.CODE_INTERNAL_ERROR, MessageConstants.ERR_INTERNAL_SERVER));
    }

    private HttpStatus resolveHttpStatus(int code) {
        return switch (code) {
            case HttpHeaderConstants.CODE_UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case HttpHeaderConstants.CODE_FORBIDDEN -> HttpStatus.FORBIDDEN;
            case HttpHeaderConstants.CODE_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case HttpHeaderConstants.CODE_INTERNAL_ERROR -> HttpStatus.INTERNAL_SERVER_ERROR;
            default -> HttpStatus.BAD_REQUEST;
        };
    }
}
