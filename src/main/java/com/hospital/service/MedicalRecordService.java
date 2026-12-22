package com.hospital.service;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.PatientDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.entity.Appointment;
import com.hospital.entity.Doctor;
import com.hospital.entity.MedicalRecord;
import com.hospital.entity.Patient;
import com.hospital.entity.Prescription;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.DBUtil;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.sql.Connection;
import java.util.List;

/**
 * 病历业务：接诊写病历，并把挂号单置为「已就诊」。
 */
public class MedicalRecordService {

    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final DoctorDao doctorDao = new DoctorDao();
    private final PatientDao patientDao = new PatientDao();
    private final PrescriptionDao prescriptionDao = new PrescriptionDao();

    public PageResult<MedicalRecord> page(String keyword, User user, int pageNo, int pageSize) {
        Integer doctorId = null;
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
        return recordDao.page(keyword, doctorId, patientId, pageNo, pageSize);
    }

    /** 某位患者的病历列表，供患者详情页使用。 */
    public List<MedicalRecord> listByPatient(Integer patientId, User viewer, int limit) {
        if (viewer.isPatient()) {
            Patient self = patientDao.findByUserId(viewer.getId());
            if (self == null || !self.getId().equals(patientId)) {
                throw new ForbiddenException("无权查看其他患者的病历");
            }
        }
        return recordDao.page(null, null, patientId, 1, limit).getList();
    }

    /** 按挂号单查病历，没有则返回 null。 */
    public MedicalRecord findByAppointmentId(Integer appointmentId) {
        return recordDao.findByAppointmentId(appointmentId);
    }

    public MedicalRecord get(Integer id) {
        ValidationUtil.requireId(id, "病历");
        MedicalRecord record = recordDao.findById(id);
        if (record == null) {
            throw new BusinessException("病历不存在");
        }
        return record;
    }

    public MedicalRecord getScoped(Integer id, User user) {
        MedicalRecord record = get(id);
        if (user.isPatient()) {
            Patient patient = patientDao.findByUserId(user.getId());
            if (patient == null || !patient.getId().equals(record.getPatientId())) {
                throw new ForbiddenException("无权查看他人的病历");
            }
        } else if (user.isDoctor()) {
            Doctor doctor = doctorDao.findByUserId(user.getId());
            if (doctor == null || !doctor.getId().equals(record.getDoctorId())) {
                throw new ForbiddenException("无权查看其他医生书写的病历");
            }
        }
        return record;
    }

    /**
     * 保存病历。
     *
     * <p>新增时必须是接诊医生本人，且挂号单处于「待就诊」；
     * 写入病历与更新挂号状态在同一事务中完成。
     */
    public int save(MedicalRecord form, User operator) {
        if (!operator.isDoctor()) {
            throw new ForbiddenException("只有医生可以书写病历");
        }
        Doctor doctor = doctorDao.findByUserId(operator.getId());
        if (doctor == null) {
            throw new BusinessException("当前账号未关联医生档案");
        }
        String diagnosis = ValidationUtil.length(form.getDiagnosis(), "诊断结论", 2, 500);
        String chief = ValidationUtil.optionalLength(form.getChiefComplaint(), "主诉", 500);
        String advice = ValidationUtil.optionalLength(form.getAdvice(), "医嘱", 500);
        form.setDiagnosis(diagnosis);
        form.setChiefComplaint(chief);
        form.setAdvice(advice);

        if (form.getId() == null) {
            Integer appointmentId = ValidationUtil.requireId(form.getAppointmentId(), "挂号单");
            final Appointment appt = appointmentDao.findById(appointmentId);
            if (appt == null) {
                throw new BusinessException("挂号单不存在");
            }
            if (!doctor.getId().equals(appt.getDoctorId())) {
                throw new ForbiddenException("只能为自己接诊的挂号单书写病历");
            }
            if (!Constants.APPT_BOOKED.equals(appt.getStatus())) {
                throw new BusinessException("只有待就诊的挂号单可以接诊，当前状态：" + appt.getStatusText());
            }
            if (recordDao.findByAppointmentId(appointmentId) != null) {
                throw new BusinessException("该挂号单已经写过病历，请直接编辑");
            }
            form.setDoctorId(doctor.getId());
            form.setPatientId(appt.getPatientId());
            return DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
                @Override
                public Integer execute(Connection conn) {
                    int id = recordDao.insert(conn, form);
                    if (appointmentDao.updateStatus(conn, appt.getId(), Constants.APPT_VISITED) == 0) {
                        throw new BusinessException("挂号状态已变更，无法完成接诊");
                    }
                    return id;
                }
            });
        }

        MedicalRecord existing = get(form.getId());
        if (!existing.getDoctorId().equals(doctor.getId()) && !operator.isAdmin()) {
            throw new ForbiddenException("只能修改自己书写的病历");
        }
        recordDao.update(form);
        return form.getId();
    }

    public void delete(Integer id, User operator) {
        MedicalRecord record = getScoped(id, operator);
        if (!operator.isDoctor() && !operator.isAdmin()) {
            throw new ForbiddenException("无权删除病历");
        }
        if (!prescriptionDao.findByRecord(id).isEmpty()) {
            throw new BusinessException("该病历已开立处方，不能删除");
        }
        recordDao.delete(id);
        AppLog.audit("RECORD", operator.getUsername(), "delete", "id=" + id + ", patient=" + record.getPatientName());
    }

    public List<Prescription> listPrescriptions(Integer recordId) {
        return prescriptionDao.findByRecord(recordId);
    }
}
