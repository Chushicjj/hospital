package com.hospital.filter;

import com.hospital.entity.User;
import com.hospital.util.AppLog;
import com.hospital.util.OnlineCounter;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 访问日志过滤器：记录每个请求的操作人、IP、耗时与状态码。
 *
 * <p>关键操作可追溯到人，出问题时能按时间定位；同时把在线人数写入 request，
 * 供页面顶部展示。
 */
public class AccessLogFilter implements Filter {

    private static final AppLog LOG = AppLog.of(AccessLogFilter.class);

    @Override
    public void init(FilterConfig filterConfig) {
        // 无初始化参数
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        long start = System.currentTimeMillis();
        // 先写入在线人数，页面渲染时才能读到
        req.setAttribute("onlineCount", OnlineCounter.current());
        try {
            chain.doFilter(request, response);
        } finally {
            long cost = System.currentTimeMillis() - start;
            User user = SecurityUtil.currentUser(req);
            String path = req.getRequestURI().substring(req.getContextPath().length());
            if (!path.startsWith("/static/")) {
                LOG.info(String.format("%s %s user=%s ip=%s status=%d cost=%dms",
                        req.getMethod(), path, user == null ? "anonymous" : user.getUsername(),
                        WebUtil.clientIp(req), resp.getStatus(), cost));
            }
        }
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
