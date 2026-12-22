package com.hospital.util;

import com.hospital.entity.User;
import com.hospital.exception.ForbiddenException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 登录态与权限判定。
 *
 * <p>登录信息只存放于 session，不通过 URL 参数传递；登录成功时重建 session，
 * 防止会话固定攻击（Session Fixation）。
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /** 当前登录用户，未登录返回 null（不会自动创建 session）。 */
    public static User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        return session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);
    }

    /** 登录：销毁旧会话后新建，避免 session id 被复用；并登记在线会话（单账号单会话）。 */
    public static void login(HttpServletRequest req, User user) {
        HttpSession old = req.getSession(false);
        if (old != null) {
            LoginSessionRegistry.unregister(old);
            old.invalidate();
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(Constants.SESSION_USER, user);
        session.setMaxInactiveInterval(30 * 60);
        LoginSessionRegistry.register(user.getId(), session);
    }

    /** 退出：整个会话作废，同时释放在线会话占用。 */
    public static void logout(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            LoginSessionRegistry.unregister(session);
            session.invalidate();
        }
    }

    /** 刷新 session 中的用户对象（资料修改后调用）。 */
    public static void refresh(HttpServletRequest req, User user) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.setAttribute(Constants.SESSION_USER, user);
        }
    }

    public static boolean hasAnyRole(User user, String... roles) {
        if (user == null || user.getRole() == null) {
            return false;
        }
        for (String role : roles) {
            if (role.equals(user.getRole())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 角色校验；不满足时抛 {@link ForbiddenException}，由统一异常处理渲染 403。
     */
    public static void requireRole(User user, String... roles) {
        if (user == null) {
            throw new ForbiddenException("请先登录后再操作");
        }
        if (!hasAnyRole(user, roles)) {
            throw new ForbiddenException("当前角色无权访问该功能");
        }
    }

    public static User requireLogin(HttpServletRequest req) {
        User user = currentUser(req);
        if (user == null) {
            throw new ForbiddenException("登录已失效，请重新登录");
        }
        return user;
    }

    public static boolean isStaff(User user) {
        return user != null && Roles.isStaff(user.getRole());
    }
}
