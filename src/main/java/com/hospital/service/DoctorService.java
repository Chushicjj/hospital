package com.hospital.service;

import com.hospital.dao.AdmissionDao;
import com.hospital.dao.AppointmentDao;
import com.hospital.dao.DepartmentDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.PrescriptionDao;
import com.hospital.dao.UserDao;
import com.hospital.entity.Department;
import com.hospital.entity.Doctor;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.util.AppLog;
import com.hospital.util.DBUtil;
import com.hospital.util.LoginSessionRegistry;
import com.hospital.util.PageResult;
import com.hospital.util.PasswordUtil;
import com.hospital.util.Roles;
import com.hospital.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.util.List;

/**
 * 医生档案业务。
 *
 * <p>新增医生需要同时写入 sys_user（登录账号）与 doctor（执业档案），
 * 两张表在同一个事务里完成，避免出现「有账号无档案」。
 */
public class DoctorService {

    private final DoctorDao doctorDao = new DoctorDao();
    private final UserDao userDao = new UserDao();
    private final DepartmentDao departmentDao = new DepartmentDao();
    private final AppointmentDao appointmentDao = new AppointmentDao();
    private final PrescriptionDao prescriptionDao = new PrescriptionDao();
    private final AdmissionDao admissionDao = new AdmissionDao();

    public PageResult<Doctor> page(String keyword, Integer deptId, Integer status, int pageNo, int pageSize) {
        return doctorDao.page(keyword, deptId, status, pageNo, pageSize);
    }

    public List<Doctor> listEnabled() {
        return doctorDao.findEnabled();
    }

    public Doctor get(Integer id) {
        ValidationUtil.requireId(id, "医生");
        Doctor doctor = doctorDao.findById(id);
        if (doctor == null) {
            throw new BusinessException("医生不存在或已被删除");
        }
        return doctor;
    }

    /** 当前登录账号对应的医生档案，null 表示不是医生。 */
    public Doctor findByUserId(Integer userId) {
        return userId == null ? null : doctorDao.findByUserId(userId);
    }

    /**
     * 新增或修改医生。
     *
     * @param form     医生档案字段
     * @param username 登录名（新增必填，修改时忽略）
     * @param password 初始密码（新增必填）
     */
    public void save(Doctor form, String username, String password, User operator) {
        Integer deptId = ValidationUtil.requireId(form.getDeptId(), "所属科室");
        Department dept = departmentDao.findById(deptId);
        if (dept == null || !dept.isEnabled()) {
            throw new BusinessException("请选择有效的启用科室");
        }
        String title = ValidationUtil.length(form.getTitle(), "职称", 2, 30);
        BigDecimal regFee = form.getRegFee() == null ? BigDecimal.ZERO : form.getRegFee();
        if (regFee.compareTo(BigDecimal.ZERO) < 0 || regFee.compareTo(new BigDecimal("1000")) > 0) {
            throw new BusinessException("挂号费应在 0~1000 元之间");
        }
        form.setTitle(title);
        form.setRegFee(regFee.setScale(2, BigDecimal.ROUND_HALF_UP));
        form.setSpecialty(ValidationUtil.optionalLength(form.getSpecialty(), "擅长领域", 100));
        form.setIntro(ValidationUtil.optionalLength(form.getIntro(), "个人简介", 500));
        if (form.getStatus() == null) {
            form.setStatus(1);
        }

        String realName = ValidationUtil.length(form.getRealName(), "医生姓名", 2, 20);
        String phone = ValidationUtil.optionalPhone(form.getPhone());

        if (form.getId() == null) {
            String loginName = ValidationUtil.username(username);
            String pwd = ValidationUtil.password(password);
            if (userDao.existsUsername(loginName, null)) {
                throw new BusinessException("登录名「" + loginName + "」已被占用");
            }
            String salt = PasswordUtil.generateSalt();
            final User user = new User();
            user.setUsername(loginName);
            user.setSalt(salt);
            user.setPasswordHash(PasswordUtil.hash(pwd, salt));
            user.setRealName(realName);
            user.setRole(Roles.DOCTOR);
            user.setDeptId(deptId);
            user.setPhone(phone);
            user.setStatus(1);

            final Doctor doctor = form;
            Integer doctorId = DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
                @Override
                public Integer execute(Connection conn) {
                    int userId = userDao.insert(conn, user);
                    doctor.setUserId(userId);
                    return doctorDao.insert(conn, doctor);
                }
            });
            form.setId(doctorId);
            AppLog.audit("DOCTOR", operator.getUsername(), "create", realName + "/" + loginName);
            return;
        }

        Doctor existing = get(form.getId());
        form.setUserId(existing.getUserId());
        doctorDao.update(form);

        // 同步账号上的姓名、科室、手机号，避免两处信息不一致
        User user = userDao.findById(existing.getUserId());
        if (user != null) {
            user.setRealName(realName);
            user.setDeptId(deptId);
            user.setPhone(phone);
            userDao.update(user);
        }
        AppLog.audit("DOCTOR", operator.getUsername(), "update", realName);
    }

    /**
     * 删除医生：存在挂号/处方/住院等历史数据时拒绝删除，改为「停诊」。
     */
    public void delete(Integer id, User operator) {
        Doctor doctor = get(id);
        long refs = appointmentDao.countByDoctor(id) + prescriptionDao.countByDoctor(id)
                + admissionDao.countByDoctor(id);
        if (refs > 0) {
            throw new BusinessException("该医生已有 " + refs + " 条历史业务记录，无法删除，请设置为「停诊」");
        }
        Integer userId = doctor.getUserId();
        DBUtil.inTransaction(new DBUtil.TxCallback<Void>() {
            @Override
            public Void execute(Connection conn) {
                doctorDao.delete(doctor.getId());
                userDao.delete(doctor.getUserId());
                return null;
            }
        });
        LoginSessionRegistry.invalidate(userId);
        AppLog.audit("DOCTOR", operator.getUsername(), "delete", doctor.getRealName() + "/userId=" + userId);
    }

    /** 在岗 / 停诊切换，停诊后不再出现在挂号下拉框。 */
    public void toggleStatus(Integer id, User operator) {
        Doctor doctor = get(id);
        int newStatus = doctor.isEnabled() ? 0 : 1;
        doctorDao.updateStatus(id, newStatus);
        AppLog.audit("DOCTOR", operator.getUsername(), "toggle",
                doctor.getRealName() + " -> " + (newStatus == 1 ? "在岗" : "停诊"));
    }
}
