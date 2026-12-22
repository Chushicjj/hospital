package com.hospital.controller;

import com.hospital.entity.Doctor;
import com.hospital.entity.Medicine;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.service.AuthService;
import com.hospital.service.DashboardService;
import com.hospital.service.DoctorService;
import com.hospital.service.MedicineService;
import com.hospital.service.PatientService;
import com.hospital.service.UserService;
import com.hospital.util.Roles;
import com.hospital.util.SecurityUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ajax 接口：返回 JSON 而不是整页 HTML，用于无刷新联想、唯一性校验和图表数据。
 *
 * <p>所有接口都经过登录过滤器，未登录返回 401 JSON。
 */
@WebServlet(name = "apiServlet", urlPatterns = {"/api/patients", "/api/username", "/api/charts", "/api/doctors", "/api/medicines", "/api/stats", "/api/security-question"})
public class ApiServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    /** 密保问题查询限流：同一会话 10 分钟内最多查询 10 次 */
    private static final String SQ_WINDOW_START = "securityQuestionWindowStart";
    private static final String SQ_WINDOW_COUNT = "securityQuestionWindowCount";
    private static final long SQ_WINDOW_MS = 10 * 60 * 1000L;
    private static final int SQ_MAX_PER_WINDOW = 10;

    private final PatientService patientService = new PatientService();
    private final UserService userService = new UserService();
    private final DoctorService doctorService = new DoctorService();
    private final MedicineService medicineService = new MedicineService();
    private final DashboardService dashboardService = new DashboardService();
    private final AuthService authService = new AuthService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String path = servletPath(req);
        User user = currentUser(req);
        if ("/api/security-question".equals(path)) {
            // 找回密码页使用：按用户名查询密保问题（白名单接口，仅返回问题文本）
            if (!allowSecurityQuestionLookup(req)) {
                WebUtil.writeJson(resp, 429, error("查询过于频繁，请稍后再试"));
                return;
            }
            String username = WebUtil.param(req, "username", "");
            String question = authService.findSecurityQuestion(username);
            Map<String, Object> body = new LinkedHashMap<String, Object>();
            body.put("found", question != null);
            body.put("question", question == null ? "" : question);
            WebUtil.writeJson(resp, body);
            return;
        }
        if ("/api/patients".equals(path)) {
            // 联想结果包含手机号与过敏史，不能向患者角色开放全库检索。
            SecurityUtil.requireRole(user, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
            searchPatients(req, resp);
        } else if ("/api/username".equals(path)) {
            checkUsername(req, resp);
        } else if ("/api/doctors".equals(path)) {
            listDoctors(req, resp);
        } else if ("/api/stats".equals(path)) {
            if (user.isPatient()) {
                WebUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, error("无权查看统计"));
                return;
            }
            WebUtil.writeJson(resp, dashboardService.statsMap());
        } else if ("/api/charts".equals(path)) {
            if (user.isPatient()) {
                WebUtil.writeJson(resp, HttpServletResponse.SC_FORBIDDEN, error("无权查看统计"));
                return;
            }
            WebUtil.writeJson(resp, dashboardService.chartData());
        } else if ("/api/medicines".equals(path)) {
            SecurityUtil.requireRole(user, Roles.ADMIN, Roles.DOCTOR, Roles.NURSE);
            listMedicines(req, resp);
        } else {
            WebUtil.writeJson(resp, HttpServletResponse.SC_NOT_FOUND, error("接口不存在"));
        }
    }

    private void searchPatients(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String keyword = WebUtil.param(req, "keyword", "");
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        if (!keyword.isEmpty()) {
            for (Patient patient : patientService.search(keyword, 10)) {
                Map<String, Object> item = new LinkedHashMap<String, Object>();
                item.put("id", patient.getId());
                item.put("name", patient.getName());
                item.put("gender", patient.getGender());
                item.put("phone", patient.getPhone());
                item.put("age", patient.getAge());
                item.put("allergy", patient.getAllergy());
                // 展示文案由服务端拼好，前端直接输出，避免依赖 JS 文件编码
                StringBuilder label = new StringBuilder();
                label.append(patient.getGender()).append(" · ").append(patient.getAge()).append(" 岁 · ")
                        .append(patient.getPhone());
                if (patient.getAllergy() != null && !patient.getAllergy().isEmpty()) {
                    label.append(" · 过敏：").append(patient.getAllergy());
                }
                item.put("label", label.toString());
                result.add(item);
            }
        }
        WebUtil.writeJson(resp, result);
    }

    private void checkUsername(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        String username = WebUtil.param(req, "username", "");
        boolean valid = username.matches("^[a-zA-Z0-9_]{4,20}$");
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("valid", valid);
        body.put("available", valid && !userService.existsUsername(username));
        WebUtil.writeJson(resp, body);
    }

    private void listDoctors(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Doctor doctor : doctorService.listEnabled()) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", doctor.getId());
            item.put("name", doctor.getRealName());
            item.put("deptName", doctor.getDeptName());
            item.put("title", doctor.getTitle());
            item.put("regFee", doctor.getRegFee());
            result.add(item);
        }
        WebUtil.writeJson(resp, result);
    }

    private void listMedicines(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Medicine medicine : medicineService.listEnabled()) {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", medicine.getId());
            item.put("name", medicine.getName());
            item.put("spec", medicine.getSpec());
            item.put("price", medicine.getPrice());
            item.put("stock", medicine.getStock());
            item.put("unit", medicine.getUnit());
            result.add(item);
        }
        WebUtil.writeJson(resp, result);
    }

    /** 会话级滑动窗口限流，降低用户名枚举与密保问题探测速度。 */
    private boolean allowSecurityQuestionLookup(HttpServletRequest req) {
        HttpSession session = req.getSession(true);
        long now = System.currentTimeMillis();
        Object start = session.getAttribute(SQ_WINDOW_START);
        int count = 0;
        if (start instanceof Long && now - (Long) start < SQ_WINDOW_MS) {
            Object old = session.getAttribute(SQ_WINDOW_COUNT);
            count = old instanceof Integer ? (Integer) old : 0;
        } else {
            session.setAttribute(SQ_WINDOW_START, now);
        }
        if (count >= SQ_MAX_PER_WINDOW) {
            return false;
        }
        session.setAttribute(SQ_WINDOW_COUNT, count + 1);
        return true;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> body = new LinkedHashMap<String, Object>();
        body.put("success", false);
        body.put("message", message);
        return body;
    }
}
