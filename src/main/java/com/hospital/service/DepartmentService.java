package com.hospital.service;

import com.hospital.dao.DepartmentDao;
import com.hospital.entity.Department;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.util.AppLog;
import com.hospital.util.PageResult;
import com.hospital.util.ValidationUtil;

import java.util.List;

/**
 * 科室管理业务。
 *
 * <p>科室是其他业务的基础字典，删除前必须确认没有在岗医生和在院患者，
 * 否则会破坏历史数据的可读性。
 */
public class DepartmentService {

    private final DepartmentDao departmentDao = new DepartmentDao();

    public List<Department> listAll() {
        return departmentDao.findAll();
    }

    public List<Department> listEnabled() {
        return departmentDao.findEnabled();
    }

    public PageResult<Department> page(String keyword, Integer status, int pageNo, int pageSize) {
        return departmentDao.page(keyword, status, pageNo, pageSize);
    }

    public Department get(Integer id) {
        ValidationUtil.requireId(id, "科室");
        Department dept = departmentDao.findById(id);
        if (dept == null) {
            throw new BusinessException("科室不存在或已被删除");
        }
        return dept;
    }

    public void save(Department form, User operator) {
        String code = ValidationUtil.notBlank(form.getCode(), "科室编码").toUpperCase();
        if (!code.matches("^[A-Z0-9]{2,20}$")) {
            throw new BusinessException("科室编码只允许 2~20 位字母或数字");
        }
        String name = ValidationUtil.length(form.getName(), "科室名称", 2, 50);
        if (departmentDao.existsCode(code, form.getId())) {
            throw new BusinessException("科室编码「" + code + "」已存在");
        }
        if (departmentDao.existsName(name, form.getId())) {
            throw new BusinessException("科室名称「" + name + "」已存在");
        }
        form.setCode(code);
        form.setName(name);
        form.setLocation(ValidationUtil.optionalLength(form.getLocation(), "科室位置", 100));
        form.setDescription(ValidationUtil.optionalLength(form.getDescription(), "科室简介", 255));
        if (form.getStatus() == null) {
            form.setStatus(1);
        }
        if (form.getId() == null) {
            departmentDao.insert(form);
            AppLog.audit("DEPT", operator.getUsername(), "create", code + "/" + name);
        } else {
            get(form.getId());
            departmentDao.update(form);
            AppLog.audit("DEPT", operator.getUsername(), "update", code + "/" + name);
        }
    }

    public void delete(Integer id, User operator) {
        Department dept = get(id);
        long doctors = departmentDao.countDoctors(id);
        if (doctors > 0) {
            throw new BusinessException("该科室还有 " + doctors + " 名医生，请先调整医生所属科室");
        }
        long inHospital = departmentDao.countInHospitalPatients(id);
        if (inHospital > 0) {
            throw new BusinessException("该科室还有 " + inHospital + " 名在院患者，无法删除");
        }
        try {
            departmentDao.delete(id);
        } catch (RuntimeException e) {
            // 历史挂号/住院记录仍引用该科室时，外键会阻止删除
            throw new BusinessException("该科室已被历史业务数据引用，建议改为「停用」而非删除");
        }
        AppLog.audit("DEPT", operator.getUsername(), "delete", dept.getCode());
    }

    public void toggleStatus(Integer id, User operator) {
        Department dept = get(id);
        int newStatus = dept.isEnabled() ? 0 : 1;
        departmentDao.updateStatus(id, newStatus);
        AppLog.audit("DEPT", operator.getUsername(), "toggle",
                dept.getCode() + " -> " + (newStatus == 1 ? "启用" : "停用"));
    }
}
