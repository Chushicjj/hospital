package com.hospital.service;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.PatientDao;
import com.hospital.entity.Appointment;
import com.hospital.entity.Bill;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.util.Date;

/**
 * 收费业务：缴费、退费与收费单查询。
 */
public class BillService {

    private final BillDao billDao = new BillDao();
    private final PatientDao patientDao = new PatientDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();

    public PageResult<Bill> page(String keyword, String status, String bizType, User user,
                                 int pageNo, int pageSize) {
        return page(keyword, status, bizType, null, user, pageNo, pageSize);
    }

    /** 支持按缴费日期查询，患者仍只能查看自己的收费单。 */
    public PageResult<Bill> page(String keyword, String status, String bizType, Date payDate,
                                 User user, int pageNo, int pageSize) {
        Integer patientId = null;
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            patientId = patient.getId();
        }
        return billDao.page(keyword, status, bizType, payDate, patientId, pageNo, pageSize);
    }

    /** 某位患者的收费单，供患者详情页使用。 */
    public java.util.List<Bill> listByPatient(Integer patientId, User viewer, int limit) {
        if (viewer.isPatient()) {
            Patient self = patientDao.findByUserId(viewer.getId());
            if (self == null || !self.getId().equals(patientId)) {
                throw new ForbiddenException("无权查看其他患者的收费单");
            }
        }
        return billDao.page(null, null, null, patientId, 1, limit).getList();
    }

    /** 按状态汇总金额，供收费页顶部卡片展示。 */
    public java.math.BigDecimal sumByStatus(String status) {
        return billDao.sumByStatus(status);
    }

    public Bill get(Integer id) {
        ValidationUtil.requireId(id, "收费单");
        Bill bill = billDao.findById(id);
        if (bill == null) {
            throw new BusinessException("收费单不存在");
        }
        return bill;
    }

    public Bill getScoped(Integer id, User user) {
        Bill bill = get(id);
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null || !patient.getId().equals(bill.getPatientId())) {
                throw new ForbiddenException("无权查看他人的收费单");
            }
        }
        return bill;
    }

    /** 缴费：仅护士/管理员可操作，且只有待缴费的单据可以收钱。 */
    public void pay(Integer id, String payMethod, User operator) {
        if (!operator.isAdmin() && !"NURSE".equals(operator.getRole())) {
            throw new ForbiddenException("只有收费窗口（护士/管理员）可以办理缴费");
        }
        Bill bill = get(id);
        if (!bill.isUnpaid()) {
            throw new BusinessException("该单据当前状态为「" + bill.getStatusText() + "」，不能重复缴费");
        }
        if (Constants.BIZ_REG.equals(bill.getBizType())) {
            Appointment appointment = appointmentDao.findById(bill.getBizId());
            if (appointment == null || Constants.APPT_CANCELLED.equals(appointment.getStatus())) {
                throw new BusinessException("挂号已取消，相关收费单不能缴费");
            }
        }
        String method = ValidationUtil.notBlank(payMethod, "支付方式");
        if (!"CASH".equals(method) && !"ALIPAY".equals(method) && !"WECHAT".equals(method)
                && !"CARD".equals(method)) {
            throw new BusinessException("不支持的支付方式");
        }
        if (billDao.pay(id, method, operator.getId(), new Date()) == 0) {
            throw new BusinessException("缴费失败，单据状态可能已变更，请刷新");
        }
        AppLog.audit("BILL", operator.getUsername(), "pay", bill.getBillNo() + " amount=" + bill.getAmount());
    }

    /** 退费：仅管理员，且只有已缴费的单据可以退。 */
    public void refund(Integer id, User operator) {
        if (!operator.isAdmin()) {
            throw new ForbiddenException("只有管理员可以办理退费");
        }
        Bill bill = get(id);
        if (!Constants.BILL_PAID.equals(bill.getStatus())) {
            throw new BusinessException("只有已缴费的单据可以退费");
        }
        if (billDao.refund(id, operator.getId()) == 0) {
            throw new BusinessException("退费失败，请刷新后重试");
        }
        AppLog.audit("BILL", operator.getUsername(), "refund", bill.getBillNo() + " amount=" + bill.getAmount());
    }
}
