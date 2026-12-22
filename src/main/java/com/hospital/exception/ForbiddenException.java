package com.hospital.exception;

/**
 * 越权异常：已登录但当前角色/数据归属不允许该操作。
 *
 * <p>由 {@link com.hospital.util.SecurityUtil} 与各 Service 的归属校验抛出，
 * 统一渲染 403 页面，而不是返回 500 或静默失败。
 */
public class ForbiddenException extends BusinessException {

    private static final long serialVersionUID = 1L;

    public ForbiddenException(String message) {
        super(message);
    }
}
