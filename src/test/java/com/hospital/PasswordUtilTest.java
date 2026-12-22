package com.hospital;

import com.hospital.util.PasswordUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/**
 * 密码哈希单元测试：验证加盐、可校验、抗篡改。
 */
public class PasswordUtilTest {

    @Test
    public void 同一密码不同账号应得到不同哈希() {
        String salt1 = PasswordUtil.generateSalt();
        String salt2 = PasswordUtil.generateSalt();
        assertNotEquals(salt1, salt2);
        String hash1 = PasswordUtil.hash("123456", salt1);
        String hash2 = PasswordUtil.hash("123456", salt2);
        assertNotEquals("相同明文在独立盐下必须不同", hash1, hash2);
        assertEquals("哈希长度应为 64 位十六进制", 64, hash1.length());
        assertEquals("盐长度应为 32 位十六进制", 32, salt1.length());
    }

    @Test
    public void 正确密码应校验通过() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash("Hospital@2026", salt);
        assertTrue(PasswordUtil.verify("Hospital@2026", salt, hash));
    }

    @Test
    public void 错误密码与明文哈希都不应通过() {
        String salt = PasswordUtil.generateSalt();
        String hash = PasswordUtil.hash("Hospital@2026", salt);
        assertFalse(PasswordUtil.verify("hospital@2026", salt, hash));
        assertFalse(PasswordUtil.verify("", salt, hash));
        assertFalse(PasswordUtil.verify("Hospital@2026", salt, "Hospital@2026"));
        assertFalse(PasswordUtil.verify(null, salt, hash));
    }

    @Test
    public void 随机密码应满足长度且可校验() {
        String pwd = PasswordUtil.randomPassword(8);
        assertEquals(8, pwd.length());
        String salt = PasswordUtil.generateSalt();
        assertTrue(PasswordUtil.verify(pwd, salt, PasswordUtil.hash(pwd, salt)));
    }
}
