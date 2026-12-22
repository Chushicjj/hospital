package com.hospital.controller;

import com.hospital.entity.Appointment;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AppointmentService;
import com.hospital.service.DepartmentService;
import com.hospital.service.DoctorService;
import com.hospital.service.MedicalRecordService;
import com.hospital.service.PatientService;
import com.hospital.util.Constants;
import com.hospital.util.DateUtil;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Arrays;
import java.util.Date;

/**
 * 挂号预约：列表、挂号、取消、删除。
 *
 * <p>列表按角色自动收敛范围；挂号成功后跳回列表（重定向），避免刷新重复挂号。
 */
@WebServlet(name = "appointmentServlet", urlPatterns = {"/appointments", "/appointments/form",
        "/appointments/save", "/appointments/view", "/appointments/cancel", "/appointments/delete"})
public class AppointmentServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AppointmentService appointmentService = new AppointmentService();
    private final DoctorService doctorService = new DoctorService();
    private final PatientService patientService = new PatientService();
    private final DepartmentService departmentService = new DepartmentService();
    private final MedicalRecordService recordService = new MedicalRecordService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/appointments/form".equals(path)) {
            showForm(req, resp, operator);
        } else if ("/appointments/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/appointments/view".equals(path)) {
            showDetail(req, resp, operator);
        } else if ("/appointments/cancel".equals(path)) {
            appointmentService.cancel(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/appointments", "挂号已取消");
        } else if ("/appointments/delete".equals(path)) {
            appointmentService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/appointments", "挂号记录已删除");
        } else {
            list(req, resp, operator);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp, User operator) {
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE, Roles.PATIENT);
        Date date = DateUtil.parseDate(WebUtil.param(req, "date"));
        req.setAttribute("page", appointmentService.page(WebUtil.param(req, "keyword"),
                WebUtil.param(req, "status"), date, WebUtil.integerParam(req, "doctorId"),
                WebUtil.integerParam(req, "deptId"), operator, pageNo(req), pageSize(req)));
        req.setAttribute("doctors", doctorService.listEnabled());
        req.setAttribute("departments", departmentService.listAll());
        forward(req, resp, "appointment/list");
    }

    /** 挂号单详情：首页和列表共用，权限沿用列表的数据归属规则。 */
    private void showDetail(HttpServletRequest req, HttpServletResponse resp, User operator) {
        Appointment appointment = appointmentService.getScoped(WebUtil.integerParam(req, "id"), operator);
        req.setAttribute("appointment", appointment);
        req.setAttribute("medicalRecord", recordService.findByAppointmentId(appointment.getId()));
        forward(req, resp, "appointment/view");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User operator) {
        if (operator.isPatient()) {
            Patient self = patientService.findByUserId(operator.getId());
            if (self == null) {
                throw new BusinessException("当前账号没有关联患者档案，无法自助挂号");
            }
            req.setAttribute("selfPatient", self);
        } else {
            SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.NURSE);
        }
        req.setAttribute("doctors", doctorService.listEnabled());
        req.setAttribute("timeSlots", Arrays.asList(Constants.TIME_SLOTS));
        req.setAttribute("today", DateUtil.formatDate(new Date()));
        forward(req, resp, "appointment/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        Integer patientId = WebUtil.integerParam(req, "patientId");
        if (operator.isPatient()) {
            Patient self = patientService.findByUserId(operator.getId());
            patientId = self == null ? null : self.getId();
        }
        Integer doctorId = WebUtil.integerParam(req, "doctorId");
        Date date = DateUtil.parseDate(WebUtil.param(req, "appointDate"));
        String slot = WebUtil.param(req, "timeSlot");
        try {
            appointmentService.create(patientId, doctorId, date, slot, WebUtil.param(req, "symptom"),
                    operator);
            redirectWithSuccess(req, resp, "/appointments", "挂号成功，请到收费窗口或在线完成缴费");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            if (operator.isPatient()) {
                req.setAttribute("selfPatient", patientService.findByUserId(operator.getId()));
            }
            req.setAttribute("doctors", doctorService.listEnabled());
            req.setAttribute("timeSlots", Arrays.asList(Constants.TIME_SLOTS));
            req.setAttribute("today", DateUtil.formatDate(new Date()));
            forward(req, resp, "appointment/form");
        }
    }
}
