package com.hospital.controller;

import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AuthService;
import com.hospital.service.DepartmentService;
import com.hospital.service.UserService;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 个人中心：查看资料、修改联系方式、修改密码。
 */
@WebServlet(name = "profileServlet", urlPatterns = {"/profile", "/profile/save", "/profile/password"})
public class ProfileServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserService userService = new UserService();
    private final AuthService authService = new AuthService();
    private final DepartmentService departmentService = new DepartmentService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String path = servletPath(req);
        if ("/profile/save".equals(path)) {
            saveProfile(req, resp);
        } else if ("/profile/password".equals(path)) {
            changePassword(req, resp);
        } else {
            User user = currentUser(req);
            req.setAttribute("profileUser", userService.get(user.getId()));
            req.setAttribute("departments", departmentService.listAll());
            forward(req, resp, "profile");
        }
    }

    private void saveProfile(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = currentUser(req);
        String realName = WebUtil.param(req, "realName");
        String phone = WebUtil.param(req, "phone");
        String email = WebUtil.param(req, "email");
        String securityQuestion = WebUtil.param(req, "securityQuestion");
        String securityAnswer = WebUtil.param(req, "securityAnswer");
        try {
            User updated = userService.updateProfile(user, realName, phone, email,
                    securityQuestion, securityAnswer);
            SecurityUtil.refresh(req, updated);
            redirectWithSuccess(req, resp, "/profile", "个人资料已更新");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("profileUser", userService.get(user.getId()));
            req.setAttribute("departments", departmentService.listAll());
            forward(req, resp, "profile");
        }
    }

    private void changePassword(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = currentUser(req);
        try {
            authService.changePassword(user.getId(), WebUtil.param(req, "oldPassword"),
                    WebUtil.param(req, "newPassword"), WebUtil.param(req, "confirmPassword"));
            redirectWithSuccess(req, resp, "/profile", "密码修改成功，请牢记新密码");
        } catch (BusinessException e) {
            req.setAttribute("pwdError", e.getMessage());
            req.setAttribute("profileUser", userService.get(user.getId()));
            req.setAttribute("departments", departmentService.listAll());
            forward(req, resp, "profile");
        }
    }
}
