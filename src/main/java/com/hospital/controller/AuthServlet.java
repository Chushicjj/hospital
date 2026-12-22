package com.hospital.controller;

import com.hospital.dto.RegisterForm;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AuthService;
import com.hospital.util.CaptchaUtil;
import com.hospital.util.Constants;
import com.hospital.util.LoginSessionRegistry;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;

/**
 * 登录、注册、找回密码、退出。
 *
 * <p>登录成功后采用「重定向」跳转到首页，避免刷新页面重复提交表单；
 * 登录失败则「转发」回登录页，保留用户名并给出具体原因。
 */
@WebServlet(name = "authServlet", urlPatterns = {"/login", "/logout", "/register", "/forgot"})
public class AuthServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 找回密码会话级防爆破：15 分钟内最多失败 5 次 */
    private static final String FORGOT_FAIL_COUNT = "forgotFailCount";
    private static final String FORGOT_LOCK_UNTIL = "forgotLockUntil";
    private static final int MAX_FORGOT_FAIL = 5;
    private static final long FORGOT_LOCK_MS = 15 * 60 * 1000L;

    private final AuthService authService = new AuthService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String path = servletPath(req);
        if ("/logout".equals(path)) {
            doLogout(req, resp);
        } else if ("/register".equals(path)) {
            doRegister(req, resp);
        } else if ("/forgot".equals(path)) {
            doForgot(req, resp);
        } else {
            doLogin(req, resp);
        }
    }

    private void doLogin(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (!isPost(req)) {
            if (currentUser(req) != null) {
                redirect(req, resp, "/dashboard");
                return;
            }
            String remembered = readRememberCookie(req);
            req.setAttribute("rememberUsername", remembered);
            req.setAttribute("rememberChecked", !remembered.isEmpty());
            forward(req, resp, "login");
            return;
        }
        String username = WebUtil.param(req, "username");
        String password = WebUtil.param(req, "password");
        String remember = WebUtil.param(req, "remember");
        req.setAttribute("username", username);
        req.setAttribute("rememberChecked", "1".equals(remember));
        try {
            CaptchaUtil.verifyAndConsume(req);
            User user = authService.login(username, password);
            // 单账号单会话：该账号已在其他终端登录时拒绝本次登录（PPT「会话已占用：阻止重复登录」）
            if (LoginSessionRegistry.isOccupied(user.getId())) {
                throw new BusinessException("该账号已在其他终端登录（会话已占用），请先退出原会话后再登录");
            }
            SecurityUtil.login(req, user);
            writeRememberCookie(req, resp, username, "1".equals(remember));
            WebUtil.flashSuccess(req, "欢迎回来，" + user.getRealName() + "（" + user.getRoleName() + "）");
            redirect(req, resp, "/dashboard");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("rememberUsername", "1".equals(remember) ? username : readRememberCookie(req));
            forward(req, resp, "login");
        }
    }

    /** 读取「记住用户名」Cookie（URL 解码，失败则忽略）。 */
    private String readRememberCookie(HttpServletRequest req) {
        Cookie[] cookies = req.getCookies();
        if (cookies == null) {
            return "";
        }
        for (Cookie cookie : cookies) {
            if (Constants.REMEMBER_USERNAME_COOKIE.equals(cookie.getName())) {
                try {
                    return URLDecoder.decode(cookie.getValue(), "UTF-8");
                } catch (Exception e) {
                    return "";
                }
            }
        }
        return "";
    }

    /**
     * 写入或清除「记住用户名」Cookie。
     * 勾选时保存 7 天（HttpOnly，脚本不可读）；不勾选则立即过期清除。
     */
    private void writeRememberCookie(HttpServletRequest req, HttpServletResponse resp,
                                     String username, boolean remember) {
        Cookie cookie;
        if (remember && username != null && !username.trim().isEmpty()) {
            try {
                cookie = new Cookie(Constants.REMEMBER_USERNAME_COOKIE,
                        URLEncoder.encode(username.trim(), "UTF-8"));
            } catch (java.io.UnsupportedEncodingException e) {
                cookie = new Cookie(Constants.REMEMBER_USERNAME_COOKIE, "");
            }
            cookie.setMaxAge(Constants.REMEMBER_USERNAME_MAX_AGE);
        } else {
            cookie = new Cookie(Constants.REMEMBER_USERNAME_COOKIE, "");
            cookie.setMaxAge(0);
        }
        String contextPath = req.getContextPath();
        cookie.setPath(contextPath == null || contextPath.isEmpty() ? "/" : contextPath);
        cookie.setHttpOnly(true);
        resp.addCookie(cookie);
    }

    private void doLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        User user = currentUser(req);
        SecurityUtil.logout(req);
        req.getSession(true).setAttribute(Constants.FLASH_SUCCESS,
                (user == null ? "" : user.getRealName() + "，") + "您已安全退出");
        redirect(req, resp, "/login");
    }

    private void doRegister(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (!isPost(req)) {
            forward(req, resp, "register");
            return;
        }
        RegisterForm form = new RegisterForm();
        form.setUsername(WebUtil.param(req, "username"));
        form.setPassword(WebUtil.param(req, "password"));
        form.setConfirmPassword(WebUtil.param(req, "confirmPassword"));
        form.setName(WebUtil.param(req, "name"));
        form.setGender(WebUtil.param(req, "gender", "男"));
        form.setPhone(WebUtil.param(req, "phone"));
        form.setEmail(WebUtil.param(req, "email"));
        form.setIdCard(WebUtil.param(req, "idCard"));
        form.setBirthDate(WebUtil.param(req, "birthDate"));
        form.setAddress(WebUtil.param(req, "address"));
        try {
            authService.register(form);
            WebUtil.flashSuccess(req, "注册成功，请使用新账号登录");
            redirect(req, resp, "/login");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("form", form);
            forward(req, resp, "register");
        }
    }

    /**
     * 找回密码：按 PPT 拓展任务 01 提供「邮箱」与「密保问题」两种身份核验方式，
     * 同时保留原有的手机号找回方式。
     */
    private void doForgot(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        if (!isPost(req)) {
            req.setAttribute("method", WebUtil.param(req, "method", "email"));
            forward(req, resp, "forgot");
            return;
        }
        String method = WebUtil.param(req, "method", "email");
        String username = WebUtil.param(req, "username");
        req.setAttribute("method", method);
        req.setAttribute("username", username);
        if (isForgotLocked(req)) {
            req.setAttribute("error", "找回密码尝试次数过多，请 15 分钟后再试");
            forward(req, resp, "forgot");
            return;
        }
        try {
            // 每次找回都必须通过图形验证码，防止脚本批量猜解密保答案/手机号
            CaptchaUtil.verifyAndConsume(req);
            String newPassword;
            if ("question".equals(method)) {
                String answer = WebUtil.param(req, "answer");
                newPassword = authService.resetPasswordByQuestion(username, answer);
                req.setAttribute("securityQuestion", authService.findSecurityQuestion(username));
            } else if ("phone".equals(method)) {
                String phone = WebUtil.param(req, "phone");
                req.setAttribute("phone", phone);
                newPassword = authService.resetPassword(username, phone);
            } else {
                String email = WebUtil.param(req, "email");
                req.setAttribute("email", email);
                newPassword = authService.resetPasswordByEmail(username, email);
            }
            clearForgotFail(req);
            req.setAttribute("newPassword", newPassword);
            req.setAttribute("info", "身份校验通过，系统已为您重置密码");
            forward(req, resp, "forgot");
        } catch (BusinessException e) {
            recordForgotFail(req);
            req.setAttribute("error", e.getMessage());
            if ("question".equals(method)) {
                req.setAttribute("securityQuestion", authService.findSecurityQuestion(username));
            }
            forward(req, resp, "forgot");
        }
    }

    private boolean isForgotLocked(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object until = session.getAttribute(FORGOT_LOCK_UNTIL);
        if (!(until instanceof Long)) {
            return false;
        }
        if (System.currentTimeMillis() < (Long) until) {
            return true;
        }
        // 锁定期已过，自动解除
        session.removeAttribute(FORGOT_LOCK_UNTIL);
        session.removeAttribute(FORGOT_FAIL_COUNT);
        return false;
    }

    private void recordForgotFail(HttpServletRequest req) {
        HttpSession session = req.getSession(true);
        int count = 0;
        Object old = session.getAttribute(FORGOT_FAIL_COUNT);
        if (old instanceof Integer) {
            count = (Integer) old;
        }
        count++;
        session.setAttribute(FORGOT_FAIL_COUNT, count);
        if (count >= MAX_FORGOT_FAIL) {
            session.setAttribute(FORGOT_LOCK_UNTIL, System.currentTimeMillis() + FORGOT_LOCK_MS);
        }
    }

    private void clearForgotFail(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.removeAttribute(FORGOT_FAIL_COUNT);
            session.removeAttribute(FORGOT_LOCK_UNTIL);
        }
    }
}
