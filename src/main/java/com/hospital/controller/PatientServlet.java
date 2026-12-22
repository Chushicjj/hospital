package com.hospital.controller;

import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.service.AppointmentService;
import com.hospital.service.BillService;
import com.hospital.service.MedicalRecordService;
import com.hospital.service.PatientService;
import com.hospital.util.DateUtil;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 患者档案：建档、修改、详情、头像上传。
 *
 * <p>患者角色的所有入口都会被收敛到自己的档案，改 URL 中的 id 也会被拦截。
 */
@WebServlet(name = "patientServlet", urlPatterns = {"/patients", "/patients/form", "/patients/save",
        "/patients/view", "/patients/delete", "/patients/avatar"})
@MultipartConfig(maxFileSize = 6 * 1024 * 1024, maxRequestSize = 8 * 1024 * 1024)
public class PatientServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final PatientService patientService = new PatientService();
    private final AppointmentService appointmentService = new AppointmentService();
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final BillService billService = new BillService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/patients/form".equals(path)) {
            showForm(req, resp, operator);
        } else if ("/patients/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/patients/view".equals(path)) {
            showDetail(req, resp, operator);
        } else if ("/patients/avatar".equals(path)) {
            uploadAvatar(req, resp, operator);
        } else if ("/patients/delete".equals(path)) {
            patientService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/patients", "患者档案已删除");
        } else {
            list(req, resp, operator);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp, User operator) {
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
        String account = WebUtil.param(req, "hasAccount");
        Boolean hasAccount = account == null || account.isEmpty() ? null : "1".equals(account);
        req.setAttribute("page", patientService.page(WebUtil.param(req, "keyword"),
                WebUtil.param(req, "gender"), hasAccount, pageNo(req), pageSize(req)));
        forward(req, resp, "patient/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User operator) {
        Integer id = WebUtil.integerParam(req, "id");
        if (operator.isPatient()) {
            Patient self = patientService.findByUserId(operator.getId());
            if (self == null) {
                throw new BusinessException("当前账号没有关联患者档案，请联系前台建档");
            }
            id = self.getId();
        }
        Patient patient = id == null ? new Patient() : patientService.getScoped(id, operator);
        req.setAttribute("formPatient", patient);
        req.setAttribute("selfEdit", operator.isPatient());
        forward(req, resp, "patient/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        Patient form = new Patient();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setName(WebUtil.param(req, "name"));
        form.setGender(WebUtil.param(req, "gender", "男"));
        form.setBirthDate(DateUtil.parseDate(WebUtil.param(req, "birthDate")));
        form.setIdCard(WebUtil.param(req, "idCard"));
        form.setPhone(WebUtil.param(req, "phone"));
        form.setAddress(WebUtil.param(req, "address"));
        form.setBloodType(WebUtil.param(req, "bloodType"));
        form.setAllergy(WebUtil.param(req, "allergy"));
        try {
            patientService.save(form, operator);
            if (operator.isPatient()) {
                redirectWithSuccess(req, resp, "/patients/view?id=" + form.getId(), "档案已更新");
            } else {
                redirectWithSuccess(req, resp, "/patients", "患者档案保存成功");
            }
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formPatient", form);
            req.setAttribute("selfEdit", operator.isPatient());
            forward(req, resp, "patient/form");
        }
    }

    private void showDetail(HttpServletRequest req, HttpServletResponse resp, User operator) {
        Integer id = WebUtil.integerParam(req, "id");
        if (operator.isPatient()) {
            Patient self = patientService.findByUserId(operator.getId());
            if (self == null) {
                throw new ForbiddenException("当前账号没有关联患者档案");
            }
            id = self.getId();
        }
        if (id == null) {
            throw new BusinessException("缺少患者编号");
        }
        Patient patient = patientService.getScoped(id, operator);
        req.setAttribute("patient", patient);
        req.setAttribute("appointments", appointmentService.listByPatient(id, operator, 10));
        req.setAttribute("records", recordService.listByPatient(id, operator, 10));
        req.setAttribute("bills", billService.listByPatient(id, operator, 10));
        forward(req, resp, "patient/view");
    }

    private void uploadAvatar(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        Integer id = WebUtil.integerParam(req, "id");
        try {
            patientService.updateAvatar(id, req.getPart("avatar"), operator);
            redirectWithSuccess(req, resp, "/patients/view?id=" + id, "头像上传成功");
        } catch (BusinessException e) {
            WebUtil.flashError(req, e.getMessage());
            redirect(req, resp, "/patients/view?id=" + id);
        }
    }
}
