package com.hospital.util;

import javax.servlet.http.HttpSession;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线登录会话登记表：同一账号只允许一个有效会话（阻止重复登录）。
 *
 * <p>课程设计实例 PPT 的运行结果中明确演示了「会话已占用：阻止重复登录」。
 * 这里用 {@code userId -> HttpSession} 的并发映射登记已登录用户：
 * <ul>
 *   <li>登录前先 {@link #isOccupied(Integer)} 判断，已被占用则拒绝本次登录；</li>
 *   <li>登录成功在 {@link SecurityUtil#login} 中登记；</li>
 *   <li>退出、会话超时或容器销毁会话时，由 {@link #unregister(HttpSession)} 释放。</li>
 * </ul>
 * 已超时的会话即使还没被容器回收，也会按最后访问时间判定为失效，避免账号被“僵尸会话”占住。
 */
public final class LoginSessionRegistry {

    private static final Map<Integer, HttpSession> ONLINE = new ConcurrentHashMap<Integer, HttpSession>();

    private LoginSessionRegistry() {
    }

    /** 该账号是否已有其他有效会话在线。 */
    public static boolean isOccupied(Integer userId) {
        if (userId == null) {
            return false;
        }
        HttpSession session = ONLINE.get(userId);
        if (session == null) {
            return false;
        }
        if (isActive(session)) {
            return true;
        }
        ONLINE.remove(userId, session);
        return false;
    }

    /** 登录成功后登记当前会话。 */
    public static void register(Integer userId, HttpSession session) {
        if (userId != null && session != null) {
            ONLINE.put(userId, session);
        }
    }

    /** 会话销毁时释放占用（退出、超时、服务器关闭都会走到这里）。 */
    public static void unregister(HttpSession session) {
        if (session != null) {
            ONLINE.values().remove(session);
        }
    }

    /** 手动移除指定账号的登记（例如测试或强制下线场景）。 */
    public static void unregister(Integer userId) {
        if (userId != null) {
            ONLINE.remove(userId);
        }
    }

    /**
     * 强制下线指定账号：移除登记并使原会话立即失效。
     *
     * <p>用于禁用账号、管理员重置密码、删除账号等场景，避免已登录会话继续操作。
     * 会话可能已被容器回收，失效时抛出的 IllegalStateException 直接忽略。
     */
    public static void invalidate(Integer userId) {
        if (userId == null) {
            return;
        }
        HttpSession session = ONLINE.remove(userId);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // 会话已失效或已超时，无需重复处理
            }
        }
    }

    private static boolean isActive(HttpSession session) {
        try {
            // 会话已失效时 getLastAccessedTime 会抛 IllegalStateException；
            // 这里不调用 getAttribute，避免把“检查是否在线”变成一次访问而续期会话。
            long lastAccessed = session.getLastAccessedTime();
            int timeout = session.getMaxInactiveInterval();
            if (timeout <= 0) {
                return true;
            }
            return System.currentTimeMillis() - lastAccessed <= timeout * 1000L;
        } catch (IllegalStateException e) {
            return false;
        }
    }
}
