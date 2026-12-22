package com.hospital.dto;

import com.hospital.entity.Appointment;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 首页统计面板的数据载体。
 *
 * <p>由 Service 聚合各 DAO 的统计结果后一次性交给 JSP，
 * 避免页面里出现多次数据库查询。
 */
public class DashboardStats implements Serializable {

    private static final long serialVersionUID = 1L;

    private long patientCount;
    private long doctorCount;
    private long todayAppointments;
    private long todayBookedAppointments;
    private long bookedAppointments;
    private long inHospital;
    private long recordCount;
    private long prescriptionCount;
    private long unpaidBills;
    private BigDecimal unpaidAmount = BigDecimal.ZERO;
    private BigDecimal todayPaidAmount = BigDecimal.ZERO;
    private long lowStockCount;
    /** 图表基准值，避免在 JSP 里做取最大值的逻辑 */
    private int weeklyMax = 1;
    private int deptMax = 1;

    /** 近 7 天挂号量：[{label: '12-08', value: 3}, ...] */
    private List<Map<String, Object>> weeklyVisits = new ArrayList<Map<String, Object>>();
    /** 本月各科室接诊量：[{label: '内科', value: 12}, ...] */
    private List<Map<String, Object>> deptStats = new ArrayList<Map<String, Object>>();
    /** 最近挂号，首页展示 5 条 */
    private List<Appointment> recentAppointments = new ArrayList<Appointment>();

    public long getPatientCount() {
        return patientCount;
    }

    public void setPatientCount(long patientCount) {
        this.patientCount = patientCount;
    }

    public long getDoctorCount() {
        return doctorCount;
    }

    public void setDoctorCount(long doctorCount) {
        this.doctorCount = doctorCount;
    }

    public long getTodayAppointments() {
        return todayAppointments;
    }

    public void setTodayAppointments(long todayAppointments) {
        this.todayAppointments = todayAppointments;
    }

    public long getTodayBookedAppointments() {
        return todayBookedAppointments;
    }

    public void setTodayBookedAppointments(long todayBookedAppointments) {
        this.todayBookedAppointments = todayBookedAppointments;
    }

    public long getBookedAppointments() {
        return bookedAppointments;
    }

    public void setBookedAppointments(long bookedAppointments) {
        this.bookedAppointments = bookedAppointments;
    }

    public long getInHospital() {
        return inHospital;
    }

    public void setInHospital(long inHospital) {
        this.inHospital = inHospital;
    }

    public long getRecordCount() {
        return recordCount;
    }

    public void setRecordCount(long recordCount) {
        this.recordCount = recordCount;
    }

    public long getPrescriptionCount() {
        return prescriptionCount;
    }

    public void setPrescriptionCount(long prescriptionCount) {
        this.prescriptionCount = prescriptionCount;
    }

    public long getUnpaidBills() {
        return unpaidBills;
    }

    public void setUnpaidBills(long unpaidBills) {
        this.unpaidBills = unpaidBills;
    }

    public BigDecimal getUnpaidAmount() {
        return unpaidAmount;
    }

    public void setUnpaidAmount(BigDecimal unpaidAmount) {
        this.unpaidAmount = unpaidAmount;
    }

    public BigDecimal getTodayPaidAmount() {
        return todayPaidAmount;
    }

    public void setTodayPaidAmount(BigDecimal todayPaidAmount) {
        this.todayPaidAmount = todayPaidAmount;
    }

    public long getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(long lowStockCount) {
        this.lowStockCount = lowStockCount;
    }

    public int getWeeklyMax() {
        return weeklyMax;
    }

    public void setWeeklyMax(int weeklyMax) {
        this.weeklyMax = weeklyMax;
    }

    public int getDeptMax() {
        return deptMax;
    }

    public void setDeptMax(int deptMax) {
        this.deptMax = deptMax;
    }

    public List<Map<String, Object>> getWeeklyVisits() {
        return weeklyVisits;
    }

    public void setWeeklyVisits(List<Map<String, Object>> weeklyVisits) {
        this.weeklyVisits = weeklyVisits;
    }

    public List<Map<String, Object>> getDeptStats() {
        return deptStats;
    }

    public void setDeptStats(List<Map<String, Object>> deptStats) {
        this.deptStats = deptStats;
    }

    /** 近 7 天挂号总量，供图表摘要和 Ajax 刷新共用。 */
    public long getWeeklyTotal() {
        return totalValue(weeklyVisits);
    }

    /** 本月挂号总量，供科室分布摘要和 Ajax 刷新共用。 */
    public long getDeptTotal() {
        return totalValue(deptStats);
    }

    private long totalValue(List<Map<String, Object>> items) {
        long total = 0;
        for (Map<String, Object> item : items) {
            Object value = item.get("value");
            if (value instanceof Number) {
                total += ((Number) value).longValue();
            }
        }
        return total;
    }

    public List<Appointment> getRecentAppointments() {
        return recentAppointments;
    }

    public void setRecentAppointments(List<Appointment> recentAppointments) {
        this.recentAppointments = recentAppointments;
    }
}
