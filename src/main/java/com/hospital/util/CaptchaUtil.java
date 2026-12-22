package com.hospital.util;

import com.hospital.exception.BusinessException;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

/**
 * 图形验证码校验工具：登录、找回密码共用同一套校验逻辑。
 *
 * <p>验证码一次性使用：无论校验成功与否，session 中的验证码都会立即清除，
 * 防止同一个验证码被重复提交。
 */
public final class CaptchaUtil {

    private CaptchaUtil() {
    }

    /**
     * 校验当前请求中的验证码参数。
     *
     * @throws BusinessException 未填写、已过期或不一致
     */
    public static void verifyAndConsume(HttpServletRequest req) {
        HttpSession session = req.getSession();
        Object expected = session.getAttribute(Constants.CAPTCHA_CODE);
        Object issuedAt = session.getAttribute(Constants.CAPTCHA_TIME);
        // 一次性使用：先移除，校验结果不影响清除
        session.removeAttribute(Constants.CAPTCHA_CODE);
        session.removeAttribute(Constants.CAPTCHA_TIME);

        String input = WebUtil.param(req, "captcha");
        if (expected == null || input == null || input.isEmpty()) {
            throw new BusinessException("请输入验证码");
        }
        long time = issuedAt instanceof Long ? (Long) issuedAt : 0L;
        if (System.currentTimeMillis() - time > Constants.CAPTCHA_TTL) {
            throw new BusinessException("验证码已过期，请点击图片刷新");
        }
        if (!expected.toString().equalsIgnoreCase(input.trim())) {
            throw new BusinessException("验证码错误，请重新输入");
        }
    }
}
