package com.stanautocard.agent.common.exception;

/**
 * 代充 Agent 凭据校验或通道执行受控异常。
 */
public class AgentExecutionException extends RuntimeException {

    /**
     * 构造仅带错误原因的受控异常。
     *
     * @param message 面向用户或审计日志的中文错误说明
     */
    public AgentExecutionException(String message) {
        super(message);
    }

    /**
     * 构造带底层异常栈的受控异常。
     *
     * @param message 中文错误说明
     * @param cause   原始异常原因
     */
    public AgentExecutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
