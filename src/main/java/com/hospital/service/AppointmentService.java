package com.hospital.service;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.PatientDao;
import com.hospital.entity.Appointment;
import com.hospital.entity.Bill;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.BillNoUtil;
import com.hospital.util.Constants;
import com.hospital.util.DBUtil;
import com.hospital.util.DateUtil;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.Arrays;
import java.util.Date;

/**
 * 挂号预约业务。
 *
 * <p>挂号是「预约 + 收费单」两个动作，必须在同一事务中完成：
 * 要么都成功，要么都不落库，不会出现挂了号却没有收费单的情况。
 */
public class AppointmentService {

    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final PatientDao patientDao = new PatientDao();
    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final BillDao billDao = new BillDao();

    /**
     * 分页查询，按角色自动收敛数据范围：
     * 患者只看自己的号，医生只看自己的号，护士/管理员看全部。
     */
    public PageResult<Appointment> page(String keyword, String status, Date date, Integer doctorId,
                                        User user, int pageNo, int pageSize) {
        return page(keyword, status, date, doctorId, null, user, pageNo, pageSize);
    }

    /** 支持按科室下钻的分页查询；其他角色数据范围规则保持不变。 */
    public PageResult<Appointment> page(String keyword, String status, Date date, Integer doctorId,
                                        Integer deptId, User user, int pageNo, int pageSize) {
        Integer patientId = null;
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            patientId = patient.getId();
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            doctorId = doctor.getId();
        }
        return appointmentDao.page(keyword, doctorId, deptId, status, date, patientId, pageNo, pageSize);
    }

    /** 某位患者的挂号记录，供患者详情页使用（患者只能看自己的）。 */
    public java.util.List<Appointment> listByPatient(Integer patientId, User viewer, int limit) {
        Patient patient = patientDao.findById(patientId);
        if (patient == null) {
            return new java.util.ArrayList<Appointment>();
        }
        if (viewer.isPatient()) {
            Patient self = patientDao.findByUserId(viewer.getId());
            if (self == null || !self.getId().equals(patientId)) {
                throw new ForbiddenException("无权查看其他患者的挂号记录");
            }
        }
        return appointmentDao.page(null, null, null, null, patientId, 1, limit).getList();
    }

    public Appointment get(Integer id) {
        ValidationUtil.requireId(id, "挂号单");
        Appointment appt = appointmentDao.findById(id);
        if (appt == null) {
            throw new BusinessException("挂号单不存在");
        }
        return appt;
    }

    /** 读取挂号单并校验数据归属。 */
    public Appointment getScoped(Integer id, User user) {
        Appointment appt = get(id);
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null || !patient.getId().equals(appt.getPatientId())) {
                throw new ForbiddenException("无权查看他人的挂号单");
            }
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor == null || !doctor.getId().equals(appt.getDoctorId())) {
                throw new ForbiddenException("无权查看其他医生的挂号单");
            }
        }
        return appt;
    }

    /**
     * 挂号。
     *
     * @param patientId 患者主键；患者角色只能给自己挂号
     * @param doctorId  医生主键
     * @param appointDate 就诊日期，不能早于今天
     * @param timeSlot  上午 / 下午
     */
    public int create(Integer patientId, Integer doctorId, Date appointDate, String timeSlot,
                      String symptom, User operator) {
        Integer patientKey = ValidationUtil.requireId(patientId, "患者");
        Patient patient = patientDao.findById(patientKey);
        if (patient == null) {
            throw new BusinessException("患者不存在，请先建档");
        }
        if (operator.isPatient()) {
            Patient self = patientDao.findByUserId(operator.getId());
            if (self == null || !self.getId().equals(patientKey)) {
                throw new ForbiddenException("只能为本人挂号");
            }
        } else if (!operator.isAdmin() && !"NURSE".equals(operator.getRole())) {
            throw new ForbiddenException("只有患者本人、护士或管理员可以挂号");
        }
        Integer doctorKey = ValidationUtil.requireId(doctorId, "医生");
        Doctor doctor = doctorDao.findById(doctorKey);
        if (doctor == null || !doctor.isEnabled()) {
            throw new BusinessException("所选医生不存在或已停诊");
        }
        if (appointDate == null) {
            throw new BusinessException("请选择就诊日期");
        }
        if (appointDate.before(DateUtil.today())) {
            throw new BusinessException("就诊日期不能早于今天");
        }
        String slot = ValidationUtil.notBlank(timeSlot, "就诊时段");
        if (!Arrays.asList(Constants.TIME_SLOTS).contains(slot)) {
            throw new BusinessException("就诊时段只能是上午或下午");
        }
        if (appointmentDao.existsDuplicate(patientKey, doctorKey, appointDate, slot)) {
            throw new BusinessException("该患者当天该时段已挂过这位医生的号");
        }
        final String symptomText = ValidationUtil.optionalLength(symptom, "主诉症状", 255);
        final BigDecimal fee = doctor.getRegFee() == null ? BigDecimal.ZERO : doctor.getRegFee();

        final Appointment appt = new Appointment();
        appt.setPatientId(patientKey);
        appt.setDoctorId(doctorKey);
        appt.setAppointDate(appointDate);
        appt.setTimeSlot(slot);
        appt.setSymptom(symptomText);
        appt.setFee(fee);
        appt.setStatus(Constants.APPT_BOOKED);

        final Bill bill = new Bill();
        bill.setBillNo(BillNoUtil.next());
        bill.setPatientId(patientKey);
        bill.setBizType(Constants.BIZ_REG);
        bill.setAmount(fee);
        bill.setStatus(Constants.BILL_UNPAID);

        Integer appointmentId = DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
            @Override
            public Integer execute(Connection conn) {
                int id = appointmentDao.insert(conn, appt);
                bill.setBizId(id);
                billDao.insert(conn, bill);
                return id;
            }
        });
        AppLog.audit("APPOINTMENT", operator.getUsername(), "create",
                "patient=" + patient.getName() + ", doctor=" + doctor.getRealName() + ", fee=" + fee);
        return appointmentId;
    }

    /** 取消挂号：只有「待就诊」可取消，收费单同步作废处理为退费。 */
    public void cancel(Integer id, User operator) {
        final Appointment appt = getScoped(id, operator);
        if (!appt.isBooked()) {
            throw new BusinessException("只有「待就诊」的挂号单可以取消，当前状态：" + appt.getStatusText());
        }
        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                if (appointmentDao.updateStatus(conn, appt.getId(), Constants.APPT_CANCELLED) == 0) {
                    throw new BusinessException("挂号状态已变更，请刷新后重试");
                }
                billDao.cancelUnpaidRegistration(conn, appt.getId(), operator.getId());
                billDao.refundPaidRegistration(conn, appt.getId(), operator.getId());
                return null;
            }
        });
        AppLog.audit("APPOINTMENT", operator.getUsername(), "cancel", "id=" + id);
    }

    /** 删除挂号记录：仅管理员，且已产生病历的挂号不允许删除。 */
    public void delete(Integer id, User operator) {
        if (!operator.isAdmin()) {
            throw new ForbiddenException("只有管理员可以删除挂号记录");
        }
        Appointment appt = get(id);
        if (recordDao.findByAppointmentId(id) != null) {
            throw new BusinessException("该挂号已产生病历，不能删除");
        }
        if (billDao.countPaidByBiz(Constants.BIZ_REG, id) > 0) {
            throw new BusinessException("该挂号单存在已缴费的收费单，不能删除，请先办理退费");
        }
        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                billDao.deleteByBiz(conn, Constants.BIZ_REG, id);
                appointmentDao.delete(conn, id);
                return null;
            }
        });
        AppLog.audit("APPOINTMENT", operator.getUsername(), "delete", "id=" + id + ", patient=" + appt.getPatientName());
    }
}
