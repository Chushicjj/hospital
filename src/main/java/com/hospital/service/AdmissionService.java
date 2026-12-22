package com.hospital.service;

import com.hospital.dao.AdmissionDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.DepartmentDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.PatientDao;
import com.hospital.entity.Admission;
import com.hospital.entity.Bill;
import com.hospital.entity.Department;
import com.hospital.entity.Doctor;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.DataAccessException;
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
import java.util.Date;

/**
 * 住院业务：入院登记、出院办理。
 *
 * <p>入院登记会同时写住院记录与押金收费单（押金大于 0 时），
 * 出院则更新状态与出院时间，均在事务中完成。
 */
public class AdmissionService {

    private final AdmissionDao admissionDao = new AdmissionDao();
    private final PatientDao patientDao = new PatientDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final DepartmentDao departmentDao = new DepartmentDao();
    private final BillDao billDao = new BillDao();

    public PageResult<Admission> page(String keyword, String status, Integer deptId, User user,
                                      int pageNo, int pageSize) {
        Integer patientId = null;
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null) {
                return PageResult.empty(pageNo, pageSize);
            }
            patientId = patient.getId();
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor != null) {
                // 医生默认看本科室，不过滤医生本人，便于查看全科床位
                deptId = doctor.getDeptId();
            }
        }
        return admissionDao.page(keyword, status, deptId, patientId, pageNo, pageSize);
    }

    public Admission get(Integer id) {
        ValidationUtil.requireId(id, "住院记录");
        Admission admission = admissionDao.findById(id);
        if (admission == null) {
            throw new BusinessException("住院记录不存在");
        }
        return admission;
    }

    /** 入院登记，返回住院记录主键。 */
    public int admit(Integer patientId, Integer deptId, Integer doctorId, String bedNo, String diagnosis,
                     BigDecimal deposit, User operator) {
        if (!operator.isAdmin() && !"NURSE".equals(operator.getRole())) {
            throw new ForbiddenException("只有护士或管理员可以办理住院");
        }
        Patient patient = patientDao.findById(ValidationUtil.requireId(patientId, "患者"));
        if (patient == null) {
            throw new BusinessException("患者不存在，请先建档");
        }
        Department dept = departmentDao.findById(ValidationUtil.requireId(deptId, "住院科室"));
        if (dept == null || !dept.isEnabled()) {
            throw new BusinessException("请选择有效的住院科室");
        }
        Doctor doctor = doctorDao.findById(ValidationUtil.requireId(doctorId, "主管医生"));
        if (doctor == null || !doctor.isEnabled()) {
            throw new BusinessException("主管医生不存在或已停诊");
        }
        if (!doctor.getDeptId().equals(deptId)) {
            throw new BusinessException("主管医生不属于所选科室");
        }
        String bed = ValidationUtil.length(bedNo, "床位号", 1, 20);
        if (admissionDao.existsInHospital(patientId)) {
            throw new BusinessException("该患者已在院，请先办理出院");
        }
        if (admissionDao.existsBedOccupied(bed, null)) {
            throw new BusinessException("床位「" + bed + "」已被占用，请更换");
        }
        final BigDecimal depositAmount = deposit == null ? BigDecimal.ZERO
                : deposit.setScale(2, BigDecimal.ROUND_HALF_UP);
        if (depositAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException("押金不能为负数");
        }

        final Admission admission = new Admission();
        admission.setPatientId(patientId);
        admission.setDeptId(deptId);
        admission.setDoctorId(doctorId);
        admission.setBedNo(bed);
        admission.setDiagnosis(ValidationUtil.optionalLength(diagnosis, "入院诊断", 200));
        admission.setAdmitTime(new Date());
        admission.setDeposit(depositAmount);
        admission.setStatus(Constants.ADM_IN_HOSPITAL);

        final Bill bill = new Bill();
        bill.setBillNo(BillNoUtil.next());
        bill.setPatientId(patientId);
        bill.setBizType(Constants.BIZ_ADMISSION);
        bill.setAmount(depositAmount);
        bill.setStatus(Constants.BILL_UNPAID);

        int admissionId;
        try {
            admissionId = DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
                @Override
                public Integer execute(Connection conn) {
                    int id = admissionDao.insert(conn, admission);
                    if (depositAmount.compareTo(BigDecimal.ZERO) > 0) {
                        bill.setBizId(id);
                        billDao.insert(conn, bill);
                    }
                    return id;
                }
            });
        } catch (DataAccessException e) {
            // 并发登记时由 uk_adm_active_patient / uk_adm_active_bed 兜底
            if (DBUtil.isDuplicateKey(e)) {
                throw new BusinessException("该患者已在院或该床位已被占用，请刷新后重试");
            }
            throw e;
        }
        AppLog.audit("ADMISSION", operator.getUsername(), "admit",
                "patient=" + patient.getName() + ", bed=" + bed + ", deposit=" + depositAmount);
        return admissionId;
    }

    /** 办理出院：只有在院患者可以出院，记录出院时间。 */
    public void discharge(Integer id, User operator) {
        if (!operator.isAdmin() && !"NURSE".equals(operator.getRole())) {
            throw new ForbiddenException("只有护士或管理员可以办理出院");
        }
        final Admission admission = get(id);
        if (!admission.isInHospital()) {
            throw new BusinessException("该患者已出院，无需重复办理");
        }
        final Date now = new Date();
        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                if (admissionDao.discharge(conn, admission.getId(), now) == 0) {
                    throw new BusinessException("出院办理失败，请刷新后重试");
                }
                return null;
            }
        });
        AppLog.audit("ADMISSION", operator.getUsername(), "discharge",
                "id=" + id + ", days=" + DateUtil.daysBetween(admission.getAdmitTime(), now));
    }

    public void delete(Integer id, User operator) {
        if (!operator.isAdmin()) {
            throw new ForbiddenException("只有管理员可以删除住院记录");
        }
        Admission admission = get(id);
        if (admission.isInHospital()) {
            throw new BusinessException("在院患者不能删除住院记录，请先办理出院");
        }
        try {
            admissionDao.delete(id);
        } catch (RuntimeException e) {
            throw new BusinessException("该住院记录存在关联收费单，无法删除");
        }
        AppLog.audit("ADMISSION", operator.getUsername(), "delete",
                "id=" + id + ", patient=" + admission.getPatientName());
    }
}
