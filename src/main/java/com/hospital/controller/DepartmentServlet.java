package com.hospital.controller;

import com.hospital.entity.Department;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.DepartmentService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 科室管理：所有员工可查看，仅管理员可维护。
 */
@WebServlet(name = "departmentServlet", urlPatterns = {"/departments", "/departments/form",
        "/departments/save", "/departments/delete", "/departments/toggle"})
public class DepartmentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DepartmentService departmentService = new DepartmentService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
        String path = servletPath(req);
        if ("/departments/form".equals(path)) {
            showForm(req, resp);
        } else if ("/departments/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/departments/delete".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            departmentService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/departments", "科室已删除");
        } else if ("/departments/toggle".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            departmentService.toggleStatus(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/departments", "科室状态已切换");
        } else {
            list(req, resp);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) {
        req.setAttribute("page", departmentService.page(WebUtil.param(req, "keyword"),
                WebUtil.integerParam(req, "status"), pageNo(req), pageSize(req)));
        forward(req, resp, "department/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) {
        SecurityUtil.requireRole(currentUser(req), Roles.ADMIN);
        Integer id = WebUtil.integerParam(req, "id");
        Department dept = id == null ? new Department() : departmentService.get(id);
        if (id == null) {
            dept.setStatus(1);
        }
        req.setAttribute("formDept", dept);
        forward(req, resp, "department/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        SecurityUtil.requireRole(operator, Roles.ADMIN);
        Department form = new Department();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setCode(WebUtil.param(req, "code"));
        form.setName(WebUtil.param(req, "name"));
        form.setLocation(WebUtil.param(req, "location"));
        form.setPhone(WebUtil.param(req, "phone"));
        form.setDescription(WebUtil.param(req, "description"));
        form.setStatus(WebUtil.intParam(req, "status", 1));
        try {
            departmentService.save(form, operator);
            redirectWithSuccess(req, resp, "/departments", "科室保存成功");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formDept", form);
            forward(req, resp, "department/form");
        }
    }
}
