package com.hospital.controller;

import com.hospital.entity.MedicalRecord;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.service.MedicalRecordService;
import com.hospital.service.MedicineService;
import com.hospital.service.PrescriptionService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 处方：医生开方、查看、护士发药。
 */
@WebServlet(name = "prescriptionServlet", urlPatterns = {"/prescriptions", "/prescriptions/form",
        "/prescriptions/save", "/prescriptions/view", "/prescriptions/dispense"})
public class PrescriptionServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final PrescriptionService prescriptionService = new PrescriptionService();
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final MedicineService medicineService = new MedicineService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User operator = currentUser(req);
        String path = servletPath(req);
        if ("/prescriptions/form".equals(path)) {
            showForm(req, resp, operator);
        } else if ("/prescriptions/save".equals(path)) {
            save(req, resp, operator);
        } else if ("/prescriptions/view".equals(path)) {
            Prescription prescription = prescriptionService.getScoped(
                    WebUtil.integerParam(req, "id"), operator);
            req.setAttribute("prescription", prescription);
            forward(req, resp, "prescription/view");
        } else if ("/prescriptions/dispense".equals(path)) {
            prescriptionService.dispense(WebUtil.integerParam(req, "id"), operator);
            redirectWithSuccess(req, resp, "/prescriptions", "发药完成");
        } else {
            SecurityUtil.requireRole(operator, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE, Roles.PATIENT);
            req.setAttribute("page", prescriptionService.page(WebUtil.param(req, "keyword"),
                    operator, pageNo(req), pageSize(req)));
            forward(req, resp, "prescription/list");
        }
    }

    private void showForm(HttpServletRequest req, HttpServletResponse resp, User operator) {
        SecurityUtil.requireRole(operator, Roles.DOCTOR);
        Integer recordId = WebUtil.integerParam(req, "recordId");
        if (recordId == null) {
            throw new BusinessException("请从病历详情页发起开方");
        }
        MedicalRecord record = recordService.getScoped(recordId, operator);
        req.setAttribute("record", record);
        req.setAttribute("medicines", medicineService.listEnabled());
        forward(req, resp, "prescription/form");
    }

    private void save(HttpServletRequest req, HttpServletResponse resp, User operator) throws Exception {
        Integer recordId = WebUtil.integerParam(req, "recordId");
        String[] medicineIdValues = req.getParameterValues("medicineId");
        String[] quantityValues = req.getParameterValues("quantity");
        String[] dosageValues = req.getParameterValues("dosage");
        try {
            Integer[] medicineIds = toIntArray(medicineIdValues);
            Integer[] quantities = toIntArray(quantityValues);
            int id = prescriptionService.create(recordId, medicineIds, quantities, dosageValues, operator);
            redirectWithSuccess(req, resp, "/prescriptions/view?id=" + id, "处方已开立，并生成待缴费用");
        } catch (BusinessException e) {
            req.setAttribute("error", e.getMessage());
            req.setAttribute("record", recordService.getScoped(recordId, operator));
            req.setAttribute("medicines", medicineService.listEnabled());
            forward(req, resp, "prescription/form");
        }
    }

    private Integer[] toIntArray(String[] values) {
        if (values == null) {
            return new Integer[0];
        }
        Integer[] result = new Integer[values.length];
        for (int i = 0; i < values.length; i++) {
            String value = values[i];
            if (value == null || value.trim().isEmpty()) {
                result[i] = null;
                continue;
            }
            try {
                result[i] = Integer.valueOf(value.trim());
            } catch (NumberFormatException e) {
                throw new BusinessException("药品数量必须是整数");
            }
        }
        return result;
    }
}
