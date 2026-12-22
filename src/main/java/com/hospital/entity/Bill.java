package com.hospital.entity;

import com.hospital.util.Constants;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/** 收费单：挂号、处方、住院押金统一在这里结算。 */
public class Bill implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String billNo;
    private Integer patientId;
    private String bizType;
    private Integer bizId;
    private BigDecimal amount;
    private String payMethod;
    private String status;
    private Integer operatorId;
    private Date payTime;
    private Date createTime;

    private String patientName;
    private String operatorName;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getBillNo() {
        return billNo;
    }

    public void setBillNo(String billNo) {
        this.billNo = billNo;
    }

    public Integer getPatientId() {
        return patientId;
    }

    public void setPatientId(Integer patientId) {
        this.patientId = patientId;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public Integer getBizId() {
        return bizId;
    }

    public void setBizId(Integer bizId) {
        this.bizId = bizId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getPayMethod() {
        return payMethod;
    }

    public void setPayMethod(String payMethod) {
        this.payMethod = payMethod;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getOperatorId() {
        return operatorId;
    }

    public void setOperatorId(Integer operatorId) {
        this.operatorId = operatorId;
    }

    public Date getPayTime() {
        return payTime;
    }

    public void setPayTime(Date payTime) {
        this.payTime = payTime;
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

    public String getOperatorName() {
        return operatorName;
    }

    public void setOperatorName(String operatorName) {
        this.operatorName = operatorName;
    }

    public String getBizTypeText() {
        if (Constants.BIZ_REG.equals(bizType)) {
            return "挂号费";
        } else if (Constants.BIZ_PRESCRIPTION.equals(bizType)) {
            return "药费";
        } else if (Constants.BIZ_ADMISSION.equals(bizType)) {
            return "住院押金";
        }
        return bizType;
    }

    public String getStatusText() {
        if (Constants.BILL_PAID.equals(status)) {
            return "已缴费";
        } else if (Constants.BILL_REFUNDED.equals(status)) {
            return "已退费";
        } else if (Constants.BILL_CANCELLED.equals(status)) {
            return "已作废";
        }
        return "待缴费";
    }

    public String getPayMethodText() {
        if (payMethod == null) {
            return "-";
        }
        if ("CASH".equals(payMethod)) {
            return "现金";
        } else if ("ALIPAY".equals(payMethod)) {
            return "支付宝";
        } else if ("WECHAT".equals(payMethod)) {
            return "微信";
        } else if ("CARD".equals(payMethod)) {
            return "银行卡";
        }
        return payMethod;
    }

    public boolean isUnpaid() {
        return Constants.BILL_UNPAID.equals(status);
    }
}
