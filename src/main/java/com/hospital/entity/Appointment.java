package com.hospital.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/** 挂号预约单。 */
public class Appointment implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private Integer patientId;
    private Integer doctorId;
    private Date appointDate;
    private String timeSlot;
    private String symptom;
    private BigDecimal fee;
    private String status;
    private Date createTime;

    private String patientName;
    private String patientGender;
    private String doctorName;
    private String deptName;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getPatientId() {
        return patientId;
    }

    public void setPatientId(Integer patientId) {
        this.patientId = patientId;
    }

    public Integer getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Integer doctorId) {
        this.doctorId = doctorId;
    }

    public Date getAppointDate() {
        return appointDate;
    }

    public void setAppointDate(Date appointDate) {
        this.appointDate = appointDate;
    }

    public String getTimeSlot() {
        return timeSlot;
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot;
    }

    public String getSymptom() {
        return symptom;
    }

    public void setSymptom(String symptom) {
        this.symptom = symptom;
    }

    public BigDecimal getFee() {
        return fee;
    }

    public void setFee(BigDecimal fee) {
        this.fee = fee;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPatientGender() {
        return patientGender;
    }

    public void setPatientGender(String patientGender) {
        this.patientGender = patientGender;
    }

    public String getDoctorName() {
        return doctorName;
    }

    public void setDoctorName(String doctorName) {
        this.doctorName = doctorName;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    /** 状态中文名，列表直接输出。 */
    public String getStatusText() {
        if ("BOOKED".equals(status)) {
            return "待就诊";
        } else if ("VISITED".equals(status)) {
            return "已就诊";
        } else if ("CANCELLED".equals(status)) {
            return "已取消";
        }
        return status;
    }

    public boolean isBooked() {
        return "BOOKED".equals(status);
    }
}
