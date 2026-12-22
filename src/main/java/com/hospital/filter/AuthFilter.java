package com.hospital.filter;

import com.hospital.dao.UserDao;
import com.hospital.entity.User;
import com.hospital.util.Constants;
import com.hospital.util.JsonUtil;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 登录拦截过滤器（对应 PPT 中的 Filter9_2 · 登录）。
 *
 * <p>继承 {@link HttpFilter}，白名单之外的请求都必须已登录；未登录时：
 * <ul>
 *   <li>普通页面 -> 重定向到登录页，并提示「请先登录」；</li>
 *   <li>Ajax 请求 -> 返回 401 JSON，前端自行处理。</li>
 * </ul>
 * 白名单必须包含登录页、注册页、验证码 Servlet 与公开 Ajax 接口，
 * 否则会形成「拦截 -> 跳登录 -> 又被拦截」的死循环。
 */
public class AuthFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    private static final Set<String> WHITELIST = new LinkedHashSet<String>(Arrays.asList(
            "/login", "/register", "/forgot", "/captcha", "/favicon.ico", "/api/username",
            "/api/security-question"));
    private static final String[] PREFIX_WHITELIST = {"/static/"};

    private final UserDao userDao = new UserDao();

    @Override
    public void init(FilterConfig filterConfig) {
        // 无初始化参数
    }

    @Override
    protected void doFilter(HttpServletRequest req, HttpServletResponse resp, FilterChain chain)
            throws IOException, ServletException {
        String path = req.getRequestURI().substring(req.getContextPath().length());

        if (isWhitelisted(path)) {
            chain.doFilter(req, resp);
            return;
        }
        User user = SecurityUtil.currentUser(req);
        if (user != null) {
            // 每次请求核对数据库最新状态：禁用/删除账号后即使会话未销毁也会立即失效，
            // 同时把角色、姓名等变更同步到 session，避免权限判断使用旧信息。
            User fresh = userDao.findById(user.getId());
            if (fresh == null || fresh.getStatus() == null || fresh.getStatus() != 1) {
                SecurityUtil.logout(req);
            } else {
                SecurityUtil.refresh(req, fresh);
                chain.doFilter(req, resp);
                return;
            }
        }
        if (WebUtil.isAjax(req)) {
            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("success", false);
            body.put("message", "登录已失效，请重新登录");
            body.put("loginUrl", req.getContextPath() + "/login");
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            resp.setContentType("application/json;charset=UTF-8");
            resp.getWriter().write(JsonUtil.toJson(body));
            return;
        }
        req.getSession(true).setAttribute(Constants.FLASH_ERROR, "请先登录后再访问该页面");
        resp.sendRedirect(req.getContextPath() + "/login");
    }

    private boolean isWhitelisted(String path) {
        if (WHITELIST.contains(path)) {
            return true;
        }
        for (String prefix : PREFIX_WHITELIST) {
            if (path.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
