package com.hospital.service;

import com.hospital.dao.AdmissionDao;
import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.MedicineDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.entity.Admission;
import com.hospital.entity.Appointment;
import com.hospital.entity.Bill;
import com.hospital.entity.Patient;
import com.hospital.entity.Prescription;
import com.hospital.entity.PrescriptionItem;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.DBUtil;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.sql.Connection;
import java.util.Date;

/**
 * 收费业务：缴费、退费与收费单查询。
 *
 * <p>退费不只改收费单状态，还会在同一事务内联动业务单据：
 * 挂号退费 -> 取消待就诊挂号；处方退费 -> 回退药品库存并标记处方已退费；
 * 住院押金退费 -> 仅允许已出院患者办理，避免在院期间押金被抽走。
 */
public class BillService {

    private final BillDao billDao = new BillDao();
    private final PatientDao patientDao = new PatientDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final PrescriptionDao prescriptionDao = new PrescriptionDao();
    private final MedicineDao medicineDao = new MedicineDao();
    private final AdmissionDao admissionDao = new AdmissionDao();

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

    /** 退费：仅管理员，且只有已缴费的单据可以退，同时联动业务单据与库存。 */
    public void refund(Integer id, User operator) {
        if (!operator.isAdmin()) {
            throw new ForbiddenException("只有管理员可以办理退费");
        }
        final Bill bill = get(id);
        if (!Constants.BILL_PAID.equals(bill.getStatus())) {
            throw new BusinessException("只有已缴费的单据可以退费");
        }

        final Appointment appointment;
        final Prescription prescription;
        final Admission admission;
        if (Constants.BIZ_REG.equals(bill.getBizType())) {
            prescription = null;
            admission = null;
            appointment = appointmentDao.findById(bill.getBizId());
            if (appointment == null) {
                throw new BusinessException("关联的挂号单不存在，无法退费");
            }
            if (!Constants.APPT_BOOKED.equals(appointment.getStatus())) {
                throw new BusinessException("挂号单当前状态为「" + appointment.getStatusText()
                        + "」，只有待就诊挂号可以退费");
            }
        } else if (Constants.BIZ_PRESCRIPTION.equals(bill.getBizType())) {
            appointment = null;
            admission = null;
            prescription = prescriptionDao.findById(bill.getBizId());
            if (prescription == null) {
                throw new BusinessException("关联的处方不存在，无法退费");
            }
            if (prescription.isDispensed()) {
                throw new BusinessException("处方已发药，不能直接退费（需先办理退药）");
            }
            if (!Constants.PRES_ISSUED.equals(prescription.getStatus())) {
                throw new BusinessException("处方当前状态为「" + prescription.getStatusText() + "」，不能退费");
            }
        } else if (Constants.BIZ_ADMISSION.equals(bill.getBizType())) {
            appointment = null;
            prescription = null;
            admission = admissionDao.findById(bill.getBizId());
            if (admission == null) {
                throw new BusinessException("关联的住院记录不存在，无法退费");
            }
            if (admission.isInHospital()) {
                throw new BusinessException("患者仍在院，不能退住院押金，请先办理出院");
            }
        } else {
            throw new BusinessException("不支持的收费业务类型：" + bill.getBizType());
        }

        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                if (billDao.refund(conn, bill.getId(), operator.getId()) == 0) {
                    throw new BusinessException("退费失败，单据状态可能已变更，请刷新后重试");
                }
                if (appointment != null) {
                    if (appointmentDao.updateStatus(conn, appointment.getId(), Constants.APPT_CANCELLED) == 0) {
                        throw new BusinessException("挂号状态已变更，退费已撤销");
                    }
                }
                if (prescription != null) {
                    if (prescriptionDao.updateStatus(conn, prescription.getId(), Constants.PRES_REFUNDED) == 0) {
                        throw new BusinessException("处方状态已变更，退费已撤销");
                    }
                    for (PrescriptionItem item : prescription.getItems()) {
                        medicineDao.restoreStock(conn, item.getMedicineId(), item.getQuantity());
                    }
                }
                return null;
            }
        });
        AppLog.audit("BILL", operator.getUsername(), "refund",
                bill.getBillNo() + " amount=" + bill.getAmount() + " biz=" + bill.getBizType() + "#" + bill.getBizId());
    }
}
