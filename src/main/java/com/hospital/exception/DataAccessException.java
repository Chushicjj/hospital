package com.hospital.exception;

/**
 * 数据访问异常：包装 SQLException 等受检异常，避免 DAO 方法到处声明 throws。
 *
 * <p>属于非预期异常，由全局异常处理记录日志并跳转 500 页面，
 * 页面不输出任何 SQL 或堆栈信息。
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
