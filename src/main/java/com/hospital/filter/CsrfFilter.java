package com.hospital.filter;

import com.hospital.util.WebUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;

/**
 * 表单请求安全过滤器。
 *
 * <p>写操作只接受 POST，并校验随表单提交的会话级 CSRF 令牌；
 * 同时输出常用安全响应头。令牌独立于登录态，登录重建 session 后会自动更新。
 */
public class CsrfFilter implements Filter {

    private static final String TOKEN_KEY = "csrfToken";
    private static final String TOKEN_PARAM = "_csrf";
    private static final SecureRandom RANDOM = new SecureRandom();

    private static final Set<String> WRITE_PATHS = new HashSet<String>(Arrays.asList(
            "/logout",
            "/profile/save", "/profile/password",
            "/users/save", "/users/delete", "/users/toggle", "/users/reset",
            "/departments/save", "/departments/delete", "/departments/toggle",
            "/doctors/save", "/doctors/delete", "/doctors/toggle",
            "/medicines/save", "/medicines/stock", "/medicines/delete", "/medicines/toggle",
            "/patients/save", "/patients/delete", "/patients/avatar",
            "/appointments/save", "/appointments/cancel", "/appointments/delete",
            "/records/save", "/records/delete", "/records/upload",
            "/prescriptions/save", "/prescriptions/dispense",
            "/admissions/save", "/admissions/discharge", "/admissions/delete",
            "/bills/pay", "/bills/refund"));

    @Override
    public void init(FilterConfig filterConfig) {
        // 无初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");

        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean post = "POST".equalsIgnoreCase(req.getMethod());
        if (WRITE_PATHS.contains(path) && !post) {
            resp.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED, "写操作必须通过 POST 表单提交");
            return;
        }
        if (post) {
            HttpSession session = req.getSession(false);
            String expected = session == null ? null : (String) session.getAttribute(TOKEN_KEY);
            String actual = req.getParameter(TOKEN_PARAM);
            if (actual == null || actual.isEmpty()) {
                actual = req.getHeader("X-CSRF-Token");
            }
            if (!matches(expected, actual)) {
                if (WebUtil.isAjax(req)) {
                    WebUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN,
                            java.util.Collections.singletonMap("message", "请求已失效，请刷新页面后重试"));
                } else {
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN, "请求已失效，请刷新页面后重试");
                }
                return;
            }
        } else if (needsToken(path)) {
            HttpSession session = req.getSession(true);
            if (session.getAttribute(TOKEN_KEY) == null) {
                byte[] bytes = new byte[32];
                RANDOM.nextBytes(bytes);
                session.setAttribute(TOKEN_KEY, Base64.getUrlEncoder().withoutPadding().encodeToString(bytes));
            }
        }
        chain.doFilter(request, response);
    }

    private boolean needsToken(String path) {
        return !path.startsWith("/static/") && !path.startsWith("/api/")
                && !"/captcha".equals(path) && !"/favicon.ico".equals(path);
    }

    private boolean matches(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
