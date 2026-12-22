package com.hospital.controller;

import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.DepartmentService;
import com.hospital.service.UserService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 员工账号管理（仅管理员）。医生账号请走医生管理，患者账号由注册产生。
 */
@WebServlet(name = "userServlet", urlPatterns = {"/users", "/users/form", "/users/save",
        "/users/delete", "/users/toggle", "/users/reset"})
public class UserServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final UserService userService = new UserService();
    private final DepartmentService departmentService = new DepartmentService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        SecurityUtil.requireRole(operator, Roles.ADMIN);
        String path = servletPath(req);
        if ("/users/form".equals(path)) {
            showForm(req, resp);
        } else if ("/users/save".equals(path)) {
            save(req, resp);
        } else if ("/users/delete".equals(path)) {
            userService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/users", "账号已删除");
        } else if ("/users/toggle".equals(path)) {
            userService.toggleStatus(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/users", "账号状态已切换");
        } else if ("/users/reset".equals(path)) {
            String newPassword = userService.resetPassword(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/users", "密码已重置，新密码：" + newPassword + "（请及时告知本人）");
        } else {
            list(req, resp);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) {
        String keyword = WebUtil.param(req, "keyword");
        String role = WebUtil.param(req, "role");
        Integer status = WebUtil.integerParam(req, "status");
        req.setAttribute("page", userService.page(keyword, role, status, pageNo(req), pageSize(req)));
        req.setAttribute("roleNames", Roles.names());
        forward(req, resp, "user/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) {
        Integer id = WebUtil.integerParam(req, "id");
        User user = id == null ? new User() : userService.get(id);
        if (id == null) {
            user.setStatus(1);
            user.setRole(Roles.NURSE);
        }
        req.setAttribute("formUser", user);
        req.setAttribute("departments", departmentService.listAll());
        req.setAttribute("roleNames", Roles.names());
        forward(req, resp, "user/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User form = new User();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setUsername(WebUtil.param(req, "username"));
        form.setRealName(WebUtil.param(req, "realName"));
        form.setRole(WebUtil.param(req, "role", Roles.NURSE));
        form.setDeptId(WebUtil.integerParam(req, "deptId"));
        form.setPhone(WebUtil.param(req, "phone"));
        form.setEmail(WebUtil.param(req, "email"));
        form.setStatus(WebUtil.intParam(req, "status", 1));
        try {
            userService.save(form, WebUtil.param(req, "password"), currentUser(req));
            redirectWithSuccess(req, resp, "/users", "账号保存成功");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formUser", form);
            req.setAttribute("departments", departmentService.listAll());
            req.setAttribute("roleNames", Roles.names());
            forward(req, resp, "user/form");
        }
    }
}
