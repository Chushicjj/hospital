package com.hospital.filter;

import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.http.HttpFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 全局字符编码过滤器：请求与响应统一 UTF-8（对应 PPT 中的 Filter9_1 · 编码）。
 *
 * <p>继承 {@link HttpFilter}，直接拿到 HttpServletRequest / HttpServletResponse，
 * 无需强制类型转换。POST 表单中文、URL 参数中文都依赖它，避免各页面各写
 * {@code request.setCharacterEncoding} 导致部分页面乱码。
 */
public class EncodingFilter extends HttpFilter {

    private static final long serialVersionUID = 1L;

    private String encoding = "UTF-8";

    @Override
    public void init(FilterConfig filterConfig) {
        String configured = filterConfig.getInitParameter("encoding");
        if (configured != null && !configured.trim().isEmpty()) {
            encoding = configured.trim();
        }
    }

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding(encoding);
        response.setCharacterEncoding(encoding);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
        // 无需释放资源
    }
}
