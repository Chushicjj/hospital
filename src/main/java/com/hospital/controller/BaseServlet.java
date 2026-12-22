package com.hospital.controller;

import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 控制器基类：统一入口、统一异常处理。
 *
 * <p>子类只实现 {@link #handle}，不再各自 try/catch，保证：
 * <ul>
 *   <li>业务异常 -> 友好的提示页（400），不输出堆栈；</li>
 *   <li>越权异常 -> 403 页面；</li>
 *   <li>未知异常 -> 记录日志 + 生成 requestId + 500 页面，便于按编号查日志；</li>
 *   <li>Ajax 请求统一返回 JSON，而不是整页 HTML。</li>
 * </ul>
 */
public abstract class BaseServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    protected final AppLog log = AppLog.of(getClass());

    /** 业务入口，子类实现。 */
    protected abstract void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception;

    @Override
    protected final void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        execute(req, resp);
    }

    @Override
    protected final void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        execute(req, resp);
    }

    private void execute(HttpServletRequest req, HttpServletResponse resp) {
        try {
            handle(req, resp);
        } catch (ForbiddenException e) {
            renderForbidden(req, resp, e);
        } catch (BusinessException e) {
            renderBusiness(req, resp, e);
        } catch (Exception e) {
            renderUnexpected(req, resp, e);
        }
    }

    private void renderForbidden(HttpServletRequest req, HttpServletResponse resp, ForbiddenException e) {
        log.warn("越权访问被拦截：" + req.getRequestURI() + " - " + e.getMessage());
        if (WebUtil.isAjax(req)) {
            writeJsonError(resp, HttpServletResponse.SC_FORBIDDEN, e.getMessage());
            return;
        }
        req.setAttribute("message", e.getMessage());
        req.setAttribute("backUrl", safeBackUrl(req));
        forward(req, resp, "error/403", HttpServletResponse.SC_FORBIDDEN);
    }

    private void renderBusiness(HttpServletRequest req, HttpServletResponse resp, BusinessException e) {
        if (WebUtil.isAjax(req)) {
            writeJsonError(resp, HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
            return;
        }
        req.setAttribute("message", e.getMessage());
        req.setAttribute("backUrl", safeBackUrl(req));
        forward(req, resp, "error/business", HttpServletResponse.SC_BAD_REQUEST);
    }

    private void renderUnexpected(HttpServletRequest req, HttpServletResponse resp, Exception e) {
        String requestId = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        log.error("[" + requestId + "] 处理请求失败：" + req.getMethod() + " " + req.getRequestURI(), e);
        if (WebUtil.isAjax(req)) {
            writeJsonError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "服务器处理失败，请联系管理员（编号 " + requestId + "）");
            return;
        }
        req.setAttribute("requestId", requestId);
        forward(req, resp, "error/500", HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
    }

    private void writeJsonError(HttpServletResponse resp, int status, String message) {
        try {
            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("success", false);
            body.put("message", message);
            WebUtil.writeJson(resp, status, body);
        } catch (IOException ex) {
            log.error("输出 JSON 失败", ex);
        }
    }

    /** 只允许回跳到本站路径，防止开放重定向。 */
    private String safeBackUrl(HttpServletRequest req) {
        String referer = req.getHeader("Referer");
        if (referer == null || referer.isEmpty()) {
            return req.getContextPath() + "/dashboard";
        }
        int idx = referer.indexOf(req.getContextPath() + "/");
        if (idx < 0) {
            return req.getContextPath() + "/dashboard";
        }
        String path = referer.substring(idx + req.getContextPath().length());
        return path.startsWith("/") ? path : "/dashboard";
    }

    protected void forward(HttpServletRequest req, HttpServletResponse resp, String view) {
        forward(req, resp, view, HttpServletResponse.SC_OK);
    }

    protected void forward(HttpServletRequest req, HttpServletResponse resp, String view, int status) {
        try {
            resp.setStatus(status);
            RequestDispatcher dispatcher = req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp");
            dispatcher.forward(req, resp);
        } catch (Exception e) {
            log.error("渲染页面失败：" + view, e);
            try {
                resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                resp.setContentType("text/html;charset=UTF-8");
                resp.getWriter().write("<h3>页面渲染失败，请稍后重试</h3>");
            } catch (IOException ignored) {
                // 响应已提交，无法再处理
            }
        }
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected void redirectWithSuccess(HttpServletRequest req, HttpServletResponse resp, String path,
                                       String message) throws IOException {
        WebUtil.flashSuccess(req, message);
        redirect(req, resp, path);
    }

    protected User currentUser(HttpServletRequest req) {
        return SecurityUtil.currentUser(req);
    }

    /** 当前请求的路径，用于一个 Servlet 处理多个 URL 时做分支。 */
    protected String servletPath(HttpServletRequest req) {
        String path = req.getServletPath();
        return path == null ? "" : path;
    }

    protected int pageNo(HttpServletRequest req) {
        return Math.max(WebUtil.intParam(req, "pageNo", 1), 1);
    }

    protected int pageSize(HttpServletRequest req) {
        int size = WebUtil.intParam(req, "pageSize", Constants.DEFAULT_PAGE_SIZE);
        return Math.min(Math.max(size, 1), Constants.MAX_PAGE_SIZE);
    }

    /** 是否 POST 提交，用于同一路径区分展示与保存。 */
    protected boolean isPost(HttpServletRequest req) {
        return "POST".equalsIgnoreCase(req.getMethod());
    }
}
