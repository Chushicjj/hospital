package com.hospital.service;

import com.hospital.dao.AdmissionDao;
import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.MedicineDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.dao.StatsDao;
import com.hospital.dto.DashboardStats;
import com.hospital.entity.Appointment;
import com.hospital.util.Constants;
import com.hospital.util.DateUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页统计业务：把分散在各 DAO 的统计值汇总成一个对象。
 *
 * <p>页面只做展示，不在 JSP 里调用 DAO，保持「JSP 无业务代码」。
 */
public class DashboardService {

    private final PatientDao patientDao = new PatientDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final AdmissionDao admissionDao = new AdmissionDao();
    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final PrescriptionDao prescriptionDao = new PrescriptionDao();
    private final BillDao billDao = new BillDao();
    private final MedicineDao medicineDao = new MedicineDao();
    private final StatsDao statsDao = new StatsDao();

    public DashboardStats load() {
        DashboardStats stats = new DashboardStats();
        stats.setPatientCount(patientDao.countAll());
        stats.setDoctorCount(doctorDao.countAll());
        stats.setTodayAppointments(appointmentDao.countToday());
        stats.setTodayBookedAppointments(appointmentDao.countTodayByStatus(Constants.APPT_BOOKED));
        stats.setBookedAppointments(appointmentDao.countByStatus(Constants.APPT_BOOKED));
        stats.setInHospital(admissionDao.countInHospital());
        stats.setRecordCount(recordDao.countAll());
        stats.setPrescriptionCount(prescriptionDao.countAll());
        stats.setUnpaidBills(billDao.countUnpaid());
        stats.setUnpaidAmount(billDao.sumByStatus(Constants.BILL_UNPAID));
        stats.setTodayPaidAmount(billDao.sumPaidToday());
        stats.setLowStockCount(medicineDao.countLowStock());
        stats.setWeeklyVisits(statsDao.weeklyAppointmentsFilled());
        stats.setDeptStats(statsDao.deptAppointments());
        stats.setWeeklyMax(maxValue(stats.getWeeklyVisits()));
        stats.setDeptMax(maxValue(stats.getDeptStats()));
        stats.setRecentAppointments(appointmentDao.page(null, null, null, null, null, 1, 5).getList());
        return stats;
    }

    /** 取图表数据中的最大值，用于计算柱子高度百分比。 */
    private int maxValue(java.util.List<Map<String, Object>> items) {
        int max = 1;
        for (Map<String, Object> item : items) {
            Object value = item.get("value");
            if (value instanceof Number && ((Number) value).intValue() > max) {
                max = ((Number) value).intValue();
            }
        }
        return max;
    }

    /**
     * 供首页刷新使用：同一份快照包含指标、图表与最近挂号，
     * 避免前端并发请求多个接口造成重复查库或数据时间不一致。
     */
    public Map<String, Object> statsMap() {
        DashboardStats s = load();
        Map<String, Object> data = new LinkedHashMap<String, Object>();
        data.put("todayAppointments", s.getTodayAppointments());
        data.put("todayBookedAppointments", s.getTodayBookedAppointments());
        data.put("bookedAppointments", s.getBookedAppointments());
        data.put("inHospital", s.getInHospital());
        data.put("patientCount", s.getPatientCount());
        data.put("unpaidAmount", s.getUnpaidAmount());
        data.put("unpaidBills", s.getUnpaidBills());
        data.put("todayPaidAmount", s.getTodayPaidAmount());
        data.put("prescriptionCount", s.getPrescriptionCount());
        data.put("doctorCount", s.getDoctorCount());
        data.put("recordCount", s.getRecordCount());
        data.put("lowStockCount", s.getLowStockCount());
        data.put("weekly", s.getWeeklyVisits());
        data.put("dept", s.getDeptStats());
        data.put("weeklyTotal", s.getWeeklyTotal());
        data.put("deptTotal", s.getDeptTotal());
        data.put("recentAppointments", recentAppointmentMaps(s.getRecentAppointments()));
        data.put("generatedAt", DateUtil.format(new java.util.Date(), "HH:mm:ss"));
        return data;
    }

    /** 将最近挂号转成页面直接可用的字段，日期格式与 JSP 首屏保持一致。 */
    private List<Map<String, Object>> recentAppointmentMaps(List<Appointment> appointments) {
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        for (Appointment item : appointments) {
            Map<String, Object> row = new LinkedHashMap<String, Object>();
            row.put("id", item.getId());
            row.put("patientName", item.getPatientName());
            row.put("doctorName", item.getDoctorName());
            row.put("deptName", item.getDeptName());
            row.put("appointDate", DateUtil.formatDate(item.getAppointDate()));
            row.put("timeSlot", item.getTimeSlot());
            row.put("status", item.getStatus());
            row.put("statusText", item.getStatusText());
            row.put("createTime", DateUtil.format(item.getCreateTime(), "MM-dd HH:mm"));
            result.add(row);
        }
        return result;
    }

    /** 供 Ajax 图表接口使用：一次返回两组图数据。 */
    public Map<String, Object> chartData() {
        java.util.Map<String, Object> data = new java.util.LinkedHashMap<String, Object>();
        data.put("weekly", statsDao.weeklyAppointmentsFilled());
        data.put("dept", statsDao.deptAppointments());
        return data;
    }
}
