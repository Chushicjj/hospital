package com.hospital.util;

import com.hospital.exception.BusinessException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.math.BigDecimal;
import java.net.URLEncoder;

/**
 * Web 层通用工具：参数读取、页面跳转、一次性提示、Ajax 判定。
 *
 * <p>控制器只负责“取参数 → 调 Service → 选视图”，这些重复动作收在这里，
 * 避免每个 Servlet 各写一套解析代码。
 */
public final class WebUtil {

    private WebUtil() {
    }

    public static String param(HttpServletRequest req, String name) {
        String value = req.getParameter(name);
        return value == null ? null : value.trim();
    }

    public static String param(HttpServletRequest req, String name, String defaultValue) {
        String value = param(req, name);
        return (value == null || value.isEmpty()) ? defaultValue : value;
    }

    public static int intParam(HttpServletRequest req, String name, int defaultValue) {
        String value = param(req, name);
        if (value == null || value.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** 可空整型参数，用于“不传 id 表示新增”这类场景。 */
    public static Integer integerParam(HttpServletRequest req, String name) {
        String value = param(req, name);
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BusinessException("参数 " + name + " 必须是整数");
        }
    }

    public static BigDecimal decimalParam(HttpServletRequest req, String name) {
        String value = param(req, name);
        if (value == null || value.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new BusinessException("参数 " + name + " 必须是数字");
        }
    }

    /** 重定向，路径自动带上下文；避免刷新重复提交表单。 */
    public static void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    public static void redirect(HttpServletRequest req, HttpServletResponse resp, String path, String message)
            throws IOException {
        flashSuccess(req, message);
        redirect(req, resp, path);
    }

    public static void flashSuccess(HttpServletRequest req, String message) {
        req.getSession().setAttribute(Constants.FLASH_SUCCESS, message);
    }

    public static void flashError(HttpServletRequest req, String message) {
        req.getSession().setAttribute(Constants.FLASH_ERROR, message);
    }

    /** 是否 Ajax 请求（用于返回 JSON 而不是整页 HTML）。 */
    public static boolean isAjax(HttpServletRequest req) {
        String requestedWith = req.getHeader("X-Requested-With");
        String accept = req.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(requestedWith)
                || (accept != null && accept.contains("application/json"));
    }

    public static String clientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.trim().isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }

    /** 输出 JSON 响应，统一 UTF-8。 */
    public static void writeJson(HttpServletResponse resp, Object data) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        try (PrintWriter writer = resp.getWriter()) {
            writer.write(JsonUtil.toJson(data));
        }
    }

    public static void writeJson(HttpServletResponse resp, int status, Object data) throws IOException {
        resp.setStatus(status);
        writeJson(resp, data);
    }

    public static String encode(String value) {
        try {
            return URLEncoder.encode(value == null ? "" : value, "UTF-8");
        } catch (Exception e) {
            return "";
        }
    }
}
