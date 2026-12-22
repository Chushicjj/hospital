package com.hospital;

import com.hospital.dao.UserDao;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.service.AuthService;
import com.hospital.service.UserService;
import com.hospital.util.LoginSessionRegistry;
import org.junit.Test;

import javax.servlet.http.HttpSession;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 账号管理集成测试：禁用、删除、重置密码后在线会话应立即失效。
 */
public class UserServiceIntegrationTest extends IntegrationTestBase {

    private final UserService userService = new UserService();
    private final UserDao userDao = new UserDao();

    @Test
    public void 禁用账号应强制下线() {
        FakeSession fake = new FakeSession();
        LoginSessionRegistry.register(6, fake.session);
        assertTrue(LoginSessionRegistry.isOccupied(6));

        User admin = userDao.findByUsername("admin");
        userService.toggleStatus(6, admin);

        assertTrue("原在线会话应被 invalidate", fake.invalidated.get());
        assertFalse(LoginSessionRegistry.isOccupied(6));
        assertEquals(0L, TestDatabase.queryLong("SELECT status FROM sys_user WHERE id = 6"));
    }

    @Test
    public void 管理员重置密码应强制下线且新密码可登录() {
        FakeSession fake = new FakeSession();
        LoginSessionRegistry.register(5, fake.session);
        User admin = userDao.findByUsername("admin");
        String newPassword = userService.resetPassword(5, admin);

        assertTrue("重置密码后原会话应失效", fake.invalidated.get());
        assertFalse(LoginSessionRegistry.isOccupied(5));
        User loggedIn = new AuthService().login("patient01", newPassword);
        assertNotNull(loggedIn);
    }

    @Test
    public void 删除账号应强制下线() {
        FakeSession fake = new FakeSession();
        LoginSessionRegistry.register(6, fake.session);
        User admin = userDao.findByUsername("admin");
        userService.delete(6, admin);
        assertTrue(fake.invalidated.get());
        assertFalse(LoginSessionRegistry.isOccupied(6));
    }

    @Test
    public void 不能禁用或删除当前登录管理员自己() {
        User admin = userDao.findByUsername("admin");
        try {
            userService.toggleStatus(admin.getId(), admin);
            fail("应拒绝禁用自己");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("不能禁用当前登录的账号"));
        }
        try {
            userService.delete(admin.getId(), admin);
            fail("应拒绝删除自己");
        } catch (BusinessException e) {
            assertTrue(e.getMessage().contains("不能删除"));
        }
    }

    @Test
    public void 患者角色调用管理员权限校验应被拒绝() {
        User patient = userDao.findByUsername("patient01");
        assertTrue(patient.isPatient());
        try {
            com.hospital.util.SecurityUtil.requireRole(patient, com.hospital.util.Roles.ADMIN);
            fail("应抛出 ForbiddenException");
        } catch (ForbiddenException e) {
            assertTrue(e.getMessage().contains("无权"));
        }
    }

    /** 只实现会话失效判定所需方法的极简 HttpSession 代理。 */
    private static final class FakeSession {
        final AtomicBoolean invalidated = new AtomicBoolean(false);
        final HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> {
                    String name = method.getName();
                    if ("getLastAccessedTime".equals(name)) {
                        return System.currentTimeMillis();
                    }
                    if ("getMaxInactiveInterval".equals(name)) {
                        return 1800;
                    }
                    if ("invalidate".equals(name)) {
                        invalidated.set(true);
                        return null;
                    }
                    if ("equals".equals(name)) {
                        return proxy == args[0];
                    }
                    if ("hashCode".equals(name)) {
                        return System.identityHashCode(proxy);
                    }
                    if ("toString".equals(name)) {
                        return "FakeSession";
                    }
                    return null;
                });
    }
}
