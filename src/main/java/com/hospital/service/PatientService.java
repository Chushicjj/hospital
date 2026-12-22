package com.hospital.service;

import com.hospital.dao.AppointmentDao;
import com.hospital.dao.BillDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.PatientDao;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.DBUtil;
import com.hospital.util.FileUploadUtil;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.util.Date;
import java.util.List;

/**
 * 患者档案业务。
 *
 * <p>这里集中体现「数据级越权控制」：患者角色只能读写自己的档案，
 * 即使手工把 URL 中的 id 改成别人的，也会被判为 403。
 */
public class PatientService {

    private final PatientDao patientDao = new PatientDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final BillDao billDao = new BillDao();

    public PageResult<Patient> page(String keyword, String gender, Boolean hasAccount, int pageNo, int pageSize) {
        return patientDao.page(keyword, gender, hasAccount, pageNo, pageSize);
    }

    public Patient get(Integer id) {
        ValidationUtil.requireId(id, "患者");
        Patient patient = patientDao.findById(id);
        if (patient == null) {
            throw new BusinessException("患者不存在或已删除");
        }
        return patient;
    }

    /** 当前登录患者对应的档案，未建档返回 null。 */
    public Patient findByUserId(Integer userId) {
        return userId == null ? null : patientDao.findByUserId(userId);
    }

    /**
     * 按当前用户权限读取患者档案。
     *
     * <p>患者只能看自己；医护人员可以看全部。
     */
    public Patient getScoped(Integer id, User user) {
        Patient patient = get(id);
        checkOwnership(patient, user);
        return patient;
    }

    public void checkOwnership(Patient patient, User user) {
        if (user == null) {
            throw new ForbiddenException("请先登录");
        }
        if (!user.isPatient()) {
            return;
        }
        if (patient.getUserId() == null || !patient.getUserId().equals(user.getId())) {
            throw new ForbiddenException("无权访问其他患者的档案");
        }
    }

    public void save(Patient form, User operator) {
        String name = ValidationUtil.length(form.getName(), "姓名", 2, 20);
        String gender = "女".equals(form.getGender()) ? "女" : "男";
        String phone = ValidationUtil.phone(form.getPhone());
        String idCard = ValidationUtil.idCard(form.getIdCard());
        Date birthDate = form.getBirthDate();
        if (birthDate == null) {
            throw new BusinessException("请填写出生日期");
        }
        if (birthDate.after(new Date())) {
            throw new BusinessException("出生日期不能晚于今天");
        }
        if (patientDao.existsIdCard(idCard, form.getId())) {
            throw new BusinessException("身份证号已存在，请勿重复建档");
        }
        form.setName(name);
        form.setGender(gender);
        form.setPhone(phone);
        form.setIdCard(idCard);
        form.setAddress(ValidationUtil.optionalLength(form.getAddress(), "联系地址", 200));
        form.setBloodType(ValidationUtil.optionalLength(form.getBloodType(), "血型", 10));
        form.setAllergy(ValidationUtil.optionalLength(form.getAllergy(), "过敏史", 200));

        if (form.getId() == null) {
            if (operator.isPatient()) {
                throw new ForbiddenException("患者账号不能为他人建档");
            }
            patientDao.insert(form);
            AppLog.audit("PATIENT", operator.getUsername(), "create", name + "/" + idCard);
            return;
        }

        Patient existing = get(form.getId());
        // 患者只能改自己的档案；医护人员可改任意档案
        checkOwnership(existing, operator);
        if (operator.isPatient() && existing.getUserId() == null) {
            throw new ForbiddenException("该档案未绑定账号，无法自助修改");
        }
        patientDao.update(form);
        AppLog.audit("PATIENT", operator.getUsername(), "update", name);
    }

    public void delete(Integer id, User operator) {
        if (!operator.isAdmin()) {
            throw new ForbiddenException("只有管理员可以删除患者档案");
        }
        Patient patient = get(id);
        long refs = appointmentDao.countByPatient(id) + recordDao.countByPatient(id)
                + billDao.countByPatient(id);
        if (refs > 0) {
            throw new BusinessException("该患者已有 " + refs + " 条业务记录，不能删除，可保留档案备查");
        }
        patientDao.delete(id);
        AppLog.audit("PATIENT", operator.getUsername(), "delete", patient.getName());
    }

    /**
     * 上传头像：校验类型/大小，重命名后存到 webapp 之外的目录。
     */
    public String updateAvatar(Integer patientId, javax.servlet.http.Part part, User operator)
            throws java.io.IOException {
        Patient patient = getScoped(patientId, operator);
        FileUploadUtil.StoredFile stored = FileUploadUtil.save(part, "patient");
        if (stored == null) {
            throw new BusinessException("请选择要上传的图片");
        }
        String old = patient.getAvatar();
        patientDao.updateAvatar(patientId, stored.getRelativePath());
        if (old != null) {
            FileUploadUtil.deleteQuietly(old);
        }
        AppLog.audit("UPLOAD", operator.getUsername(), "avatar", patient.getName() + " -> " + stored.getRelativePath());
        return stored.getRelativePath();
    }

    /** Ajax 联想搜索，限制返回条数，避免一次拉全表。 */
    public List<Patient> search(String keyword, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        return patientDao.search(keyword, safeLimit);
    }
}
