package com.hospital.controller;

import com.hospital.entity.Admission;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AdmissionService;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 住院管理：入院登记、出院办理。
 */
@WebServlet(name = "admissionServlet", urlPatterns = {"/admissions", "/admissions/form",
        "/admissions/save", "/admissions/discharge", "/admissions/delete"})
public class AdmissionServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AdmissionService admissionService = new AdmissionService();
    private final DepartmentService departmentService = new DepartmentService();
    private final DoctorService doctorService = new DoctorService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/admissions/form".equals(path)) {
            SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.NURSE);
            req.setAttribute("departments", departmentService.listEnabled());
            req.setAttribute("doctors", doctorService.listEnabled());
            forward(req, resp, "admission/form");
        } else if ("/admissions/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/admissions/discharge".equals(path)) {
            admissionService.discharge(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/admissions", "出院办理完成");
        } else if ("/admissions/delete".equals(path)) {
            admissionService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/admissions", "住院记录已删除");
        } else {
            SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE, Roles.PATIENT);
            req.setAttribute("page", admissionService.page(WebUtil.param(req, "keyword"),
                    WebUtil.param(req, "status"), WebUtil.integerParam(req, "deptId"), operator,
                    pageNo(req), pageSize(req)));
            req.setAttribute("departments", departmentService.listAll());
            forward(req, resp, "admission/list");
        }
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.NURSE);
        Integer patientId = WebUtil.integerParam(req, "patientId");
        Integer deptId = WebUtil.integerParam(req, "deptId");
        Integer doctorId = WebUtil.integerParam(req, "doctorId");
        try {
            admissionService.admit(patientId, deptId, doctorId, WebUtil.param(req, "bedNo"),
                    WebUtil.param(req, "diagnosis"), WebUtil.decimalParam(req, "deposit"), operator);
            redirectWithSuccess(req, resp, "/admissions", "入院登记成功，已生成押金收费单");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("departments", departmentService.listEnabled());
            req.setAttribute("doctors", doctorService.listEnabled());
            req.setAttribute("form", "1");
            forward(req, resp, "admission/form");
        }
    }
}
