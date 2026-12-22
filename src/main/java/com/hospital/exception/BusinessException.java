package com.hospital.exception;

/**
 * 业务异常：可预期的、需要提示给用户的错误（如用户名已存在、库存不足）。
 *
 * <p>由 Service 层抛出，BaseServlet 统一捕获后转成页面提示，
 * 不把堆栈暴露给浏览器。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }

    public BusinessException(String message, Throwable cause) {
        super(message, cause);
    }
}
