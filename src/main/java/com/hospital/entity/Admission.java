package com.hospital.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/** 住院记录。 */
public class Admission implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private Integer patientId;
    private Integer deptId;
    private Integer doctorId;
    private String bedNo;
    private String diagnosis;
    private Date admitTime;
    private Date dischargeTime;
    private BigDecimal deposit;
    private String status;

    private String patientName;
    private String doctorName;
    private String deptName;
    private long days;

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

    public Integer getDeptId() {
        return deptId;
    }

    public void setDeptId(Integer deptId) {
        this.deptId = deptId;
    }

    public Integer getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Integer doctorId) {
        this.doctorId = doctorId;
    }

    public String getBedNo() {
        return bedNo;
    }

    public void setBedNo(String bedNo) {
        this.bedNo = bedNo;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public Date getAdmitTime() {
        return admitTime;
    }

    public void setAdmitTime(Date admitTime) {
        this.admitTime = admitTime;
    }

    public Date getDischargeTime() {
        return dischargeTime;
    }

    public void setDischargeTime(Date dischargeTime) {
        this.dischargeTime = dischargeTime;
    }

    public BigDecimal getDeposit() {
        return deposit;
    }

    public void setDeposit(BigDecimal deposit) {
        this.deposit = deposit;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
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

    public long getDays() {
        return days;
    }

    public void setDays(long days) {
        this.days = days;
    }

    public String getStatusText() {
        return "DISCHARGED".equals(status) ? "已出院" : "在院";
    }

    public boolean isInHospital() {
        return "IN_HOSPITAL".equals(status);
    }
}
