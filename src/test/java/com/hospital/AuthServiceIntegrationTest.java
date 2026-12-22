package com.hospital;

import com.hospital.dao.UserDao;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AuthService;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 认证服务集成测试：登录失败锁定、禁用账号拦截、找回密码重置与解锁。
 */
public class AuthServiceIntegrationTest extends IntegrationTestBase {

    private final AuthService authService = new AuthService();
    private final UserDao userDao = new UserDao();

    @Test
    public void 连续输错三次应锁定账号且邮箱重置后解锁() {
        assertBusiness(() -> authService.login("patient02", "wrong-1"), "还可尝试 2 次");
        assertBusiness(() -> authService.login("patient02", "wrong-2"), "还可尝试 1 次");
        assertBusiness(() -> authService.login("patient02", "wrong-3"), "已锁定");
        // 第 4 次即使密码正确也应被当日锁定拦截
        assertBusiness(() -> authService.login("patient02", "123456"), "已锁定");
        assertEquals(3L, TestDatabase.queryLong(
                "SELECT failed_count FROM sys_user WHERE username = 'patient02'"));

        String newPassword = authService.resetPasswordByEmail("patient02", "patient02@renhe.com");
        assertNotNull(newPassword);
        assertEquals(8, newPassword.length());
        assertEquals(0L, TestDatabase.queryLong(
                "SELECT failed_count FROM sys_user WHERE username = 'patient02'"));
        User loggedIn = authService.login("patient02", newPassword);
        assertEquals("patient02", loggedIn.getUsername());
    }

    @Test
    public void 密保答案错误应拒绝且正确后可重置密码() {
        assertBusiness(() -> authService.resetPasswordByQuestion("patient01", "北京"), "密保答案不正确");
        String newPassword = authService.resetPasswordByQuestion("patient01", "南京");
        assertEquals(8, newPassword.length());
        assertNotNull(authService.login("patient01", newPassword));
    }

    @Test
    public void 手机号不一致应拒绝且一致后可重置密码() {
        assertBusiness(() -> authService.resetPassword("patient01", "13900000000"), "预留信息不一致");
        String newPassword = authService.resetPassword("patient01", "13900000001");
        assertNotNull(authService.login("patient01", newPassword));
    }

    @Test
    public void 禁用账号不能登录() {
        userDao.updateStatus(6, 0);
        User disabled = userDao.findByUsername("patient02");
        assertNotNull(disabled);
        assertEquals(0, disabled.getStatus().intValue());
        assertBusiness(() -> authService.login("patient02", "123456"), "已被禁用");
    }

    @Test
    public void 登录成功后应清零失败次数() {
        assertBusiness(() -> authService.login("patient01", "bad-password"), "用户名或密码错误");
        assertEquals(1L, TestDatabase.queryLong(
                "SELECT failed_count FROM sys_user WHERE username = 'patient01'"));
        assertNotNull(authService.login("patient01", "123456"));
        assertEquals(0L, TestDatabase.queryLong(
                "SELECT failed_count FROM sys_user WHERE username = 'patient01'"));
    }

    private void assertBusiness(Runnable action, String expectedMessagePart) {
        try {
            action.run();
            fail("应抛出 BusinessException：" + expectedMessagePart);
        } catch (BusinessException e) {
            assertTrue("实际提示：" + e.getMessage(), e.getMessage().contains(expectedMessagePart));
        }
    }
}
