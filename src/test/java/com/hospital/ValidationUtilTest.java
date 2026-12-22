package com.hospital;

import com.hospital.exception.BusinessException;
import com.hospital.util.ValidationUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 服务端校验单元测试：覆盖身份证校验位、手机号、用户名等规则。
 */
public class ValidationUtilTest {

    @Test
    public void 合法身份证应通过() {
        // 110101199003076616 为符合校验位算法的测试号码
        assertEquals("110101199003076616", ValidationUtil.idCard("110101199003076616"));
    }

    @Test(expected = BusinessException.class)
    public void 身份证校验位错误应拒绝() {
        ValidationUtil.idCard("110101199003076611");
    }

    @Test(expected = BusinessException.class)
    public void 身份证长度不足应拒绝() {
        ValidationUtil.idCard("110101900307661");
    }

    @Test
    public void 手机号规则() {
        assertEquals("13800138000", ValidationUtil.phone("13800138000"));
        assertNull(ValidationUtil.optionalPhone("  "));
    }

    @Test(expected = BusinessException.class)
    public void 非法手机号应拒绝() {
        ValidationUtil.phone("12345");
    }

    @Test
    public void 用户名规则() {
        assertEquals("doctor_01", ValidationUtil.username("doctor_01"));
    }

    @Test(expected = BusinessException.class)
    public void 含特殊字符的用户名应拒绝() {
        ValidationUtil.username("doctor' OR 1=1 --");
    }

    @Test(expected = BusinessException.class)
    public void 过短密码应拒绝() {
        ValidationUtil.password("123");
    }

    @Test(expected = BusinessException.class)
    public void 空白必填项应拒绝() {
        ValidationUtil.notBlank("   ", "姓名");
    }
}
