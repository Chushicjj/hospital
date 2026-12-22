package com.hospital.controller;

import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.service.AppointmentService;
import com.hospital.service.BillService;
import com.hospital.service.DashboardService;
import com.hospital.service.MedicalRecordService;
import com.hospital.service.PatientService;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

/**
 * 首页：医护人员看全院统计，患者看自己的就诊概览。
 *
 * <p>同一个 URL 按角色给出两种视图，避免患者看到全院数据（信息越权）。
 */
@WebServlet(name = "dashboardServlet", urlPatterns = "/dashboard")
public class DashboardServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final DashboardService dashboardService = new DashboardService();
    private final PatientService patientService = new PatientService();
    private final AppointmentService appointmentService = new AppointmentService();
    private final MedicalRecordService recordService = new MedicalRecordService();
    private final BillService billService = new BillService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = currentUser(req);
        if (user.isPatient()) {
            Patient patient = patientService.findByUserId(user.getId());
            req.setAttribute("patient", patient);
            if (patient != null) {
                req.setAttribute("myAppointments",
                        appointmentService.page(null, null, null, null, user, 1, 5).getList());
                req.setAttribute("myRecords", recordService.page(null, user, 1, 5).getList());
                req.setAttribute("myBills", billService.page(null, null, null, user, 1, 5).getList());
            }
            forward(req, resp, "dashboard-patient");
            return;
        }
        req.setAttribute("stats", dashboardService.load());
        java.util.Date now = new java.util.Date();
        req.setAttribute("today", com.hospital.util.DateUtil.formatDate(now));
        req.setAttribute("todayText", new java.text.SimpleDateFormat("yyyy年MM月dd日 EEEE",
                java.util.Locale.SIMPLIFIED_CHINESE).format(now));
        req.setAttribute("statTime", com.hospital.util.DateUtil.format(now, "HH:mm:ss"));
        forward(req, resp, "dashboard");
    }
}
