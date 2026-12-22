package com.hospital.controller;

import com.hospital.entity.Appointment;
import com.hospital.entity.MedicalRecord;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.AppointmentService;
import com.hospital.service.AttachmentService;
import com.hospital.service.MedicalRecordService;
import com.hospital.util.Constants;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 病历：接诊书写、查看、上传检查报告附件。
 */
@WebServlet(name = "recordServlet", urlPatterns = {"/records", "/records/form", "/records/save",
        "/records/view", "/records/delete", "/records/upload"})
@MultipartConfig(maxFileSize = 6 * 1024 * 1024, maxRequestSize = 12 * 1024 * 1024)
public class MedicalRecordServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final MedicalRecordService recordService = new MedicalRecordService();
    private final AppointmentService appointmentService = new AppointmentService();
    private final AttachmentService attachmentService = new AttachmentService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/records/form".equals(path)) {
            showForm(req, resp, operator);
        } else if ("/records/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/records/view".equals(path)) {
            showDetail(req, resp, operator);
        } else if ("/records/upload".equals(path)) {
            upload(req, resp, operator);
        } else if ("/records/delete".equals(path)) {
            recordService.delete(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/records", "病历已删除");
        } else {
            list(req, resp, operator);
        }
    }

    private void list(HttpServletRequest req, HttpServletResponse resp, User operator) {
        SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE, Roles.PATIENT);
        req.setAttribute("page", recordService.page(WebUtil.param(req, "keyword"), operator,
                pageNo(req), pageSize(req)));
        forward(req, resp, "record/list");
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        SecurityUtil.requireRole(operator, Roles.DOCTOR);
        Integer id = WebUtil.integerParam(req, "id");
        if (id != null) {
            MedicalRecord record = recordService.getScoped(id, operator);
            req.setAttribute("formRecord", record);
            req.setAttribute("appointment", appointmentService.get(record.getAppointmentId()));
            forward(req, resp, "record/form");
            return;
        }
        Integer appointmentId = WebUtil.integerParam(req, "appointmentId");
        if (appointmentId == null) {
            throw new BusinessException("请从挂号列表选择需要接诊的患者");
        }
        Appointment appointment = appointmentService.getScoped(appointmentId, operator);
        if (Constants.APPT_CANCELLED.equals(appointment.getStatus())) {
            throw new BusinessException("该挂号单已取消，不能接诊");
        }
        MedicalRecord existing = recordService.findByAppointmentId(appointmentId);
        if (existing != null) {
            // 已写过病历的挂号单直接跳到查看页，避免重复开单
            redirect(req, resp, "/records/view?id=" + existing.getId());
            return;
        }
        MedicalRecord record = new MedicalRecord();
        record.setAppointmentId(appointmentId);
        record.setChiefComplaint(appointment.getSymptom());
        req.setAttribute("formRecord", record);
        req.setAttribute("appointment", appointment);
        forward(req, resp, "record/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        MedicalRecord form = new MedicalRecord();
        form.setId(WebUtil.integerParam(req, "id"));
        form.setAppointmentId(WebUtil.integerParam(req, "appointmentId"));
        form.setChiefComplaint(WebUtil.param(req, "chiefComplaint"));
        form.setDiagnosis(WebUtil.param(req, "diagnosis"));
        form.setAdvice(WebUtil.param(req, "advice"));
        try {
            int id = recordService.save(form, operator);
            redirectWithSuccess(req, resp, "/records/view?id=" + id, "病历已保存");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("formRecord", form);
            if (form.getAppointmentId() != null) {
                req.setAttribute("appointment", appointmentService.get(form.getAppointmentId()));
            }
            forward(req, resp, "record/form");
        }
    }

    private void showDetail(HttpServletRequest req, HttpServletResponse resp, User operator) {
        Integer id = WebUtil.integerParam(req, "id");
        MedicalRecord record = recordService.getScoped(id, operator);
        req.setAttribute("record", record);
        req.setAttribute("prescriptions", recordService.listPrescriptions(id));
        req.setAttribute("attachments", attachmentService.listByRecord(id));
        forward(req, resp, "record/view");
    }

    private void upload(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        Integer recordId = WebUtil.integerParam(req, "id");
        try {
            recordService.getScoped(recordId, operator);
            if (operator.isPatient()) {
                throw new BusinessException("患者不能上传病历附件，请联系医生");
            }
            attachmentService.store(req.getPart("file"), Constants.ATT_RECORD, recordId, operator);
            redirectWithSuccess(req, resp, "/records/view?id=" + recordId, "附件上传成功");
        } catch (BusinessException e) {
            WebUtil.flashError(req, e.getMessage());
            redirect(req, resp, "/records/view?id=" + recordId);
        }
    }
}
