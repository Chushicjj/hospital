package com.hospital.controller;

import com.hospital.entity.Doctor;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.math.BigDecimal;

/**
 * 医生管理：员工可查看，管理员可维护。
 *
 * <p>新增医生时会同时创建登录账号，这一步在 Service 的事务中完成。
 */
@WebServlet(name = "doctorServlet", urlPatterns = {"/doctors", "/doctors/form", "/doctors/save",
        "/doctors/delete", "/doctors/toggle"})
public class DoctorServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DoctorService doctorService = new DoctorService();
    private final DepartmentService departmentService = new DepartmentService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
        String path = servletPath(req);
        if ("/doctors/form".equals(path)) {
            showForm(req, resp);
        } else if ("/doctors/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/doctors/delete".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            doctorService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/doctors", "医生已删除");
        } else if ("/doctors/toggle".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN);
            doctorService.toggleStatus(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/doctors", "医生出诊状态已切换");
        } else {
            list(req, resp);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp) {
        req.setAttribute("page", doctorService.page(WebUtil.param(req, "keyword"),
                WebUtil.integerParam(req, "deptId"), WebUtil.integerParam(req, "status"),
                pageNo(req), pageSize(req)));
        req.setAttribute("departments", departmentService.listAll());
        forward(req, resp, "doctor/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp) {
        SecurityUtil.requireRole(currentUser(req), Roles.ADMIN);
        Integer id = WebUtil.integerParam(req, "id");
        Doctor doctor = id == null ? new Doctor() : doctorService.get(id);
        if (id == null) {
            doctor.setStatus(1);
            doctor.setRegFee(new BigDecimal("20.00"));
        }
        req.setAttribute("formDoctor", doctor);
        req.setAttribute("departments", departmentService.listEnabled());
        forward(req, resp, "doctor/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        SecurityUtil.requireRole(operator, Roles.ADMIN);
        Doctor form = new Doctor();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setDeptId(WebUtil.integerParam(req, "deptId"));
        form.setTitle(WebUtil.param(req, "title"));
        form.setSpecialty(WebUtil.param(req, "specialty"));
        form.setIntro(WebUtil.param(req, "intro"));
        form.setRegFee(WebUtil.decimalParam(req, "regFee"));
        form.setStatus(WebUtil.intParam(req, "status", 1));
        form.setRealName(WebUtil.param(req, "realName"));
        form.setPhone(WebUtil.param(req, "phone"));
        try {
            doctorService.save(form, WebUtil.param(req, "username"), WebUtil.param(req, "password"),
                    operator);
            redirectWithSuccess(req, resp, "/doctors", "医生信息保存成功");
        } catch (BusinessException e) {
            form.setUsername(WebUtil.param(req, "username"));
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formDoctor", form);
            req.setAttribute("departments", departmentService.listEnabled());
            forward(req, resp, "doctor/form");
        }
    }
}
