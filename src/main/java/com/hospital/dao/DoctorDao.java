package com.hospital.dao;

import com.hospital.entity.Doctor;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 医生档案数据访问。
 *
 * <p>医生与登录账号是 1:1 关系，列表查询把真实姓名、手机号、科室名一起取出，
 * 页面无需再按 user_id 二次查询。
 */
public class DoctorDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT doc.id, doc.user_id, doc.dept_id, doc.title, doc.specialty, doc.intro, doc.reg_fee, "
                    + "doc.status, doc.create_time, u.real_name, u.username, u.phone, d.name AS dept_name "
                    + "FROM doctor doc "
                    + "JOIN sys_user u ON doc.user_id = u.id "
                    + "JOIN department d ON doc.dept_id = d.id ";

    private static final RowMapper<Doctor> MAPPER = new RowMapper<Doctor>() {
        @Override
        public Doctor map(ResultSet rs) throws SQLException {
            Doctor doctor = new Doctor();
            doctor.setId(rs.getInt("id"));
            doctor.setUserId(rs.getInt("user_id"));
            doctor.setDeptId(rs.getInt("dept_id"));
            doctor.setTitle(rs.getString("title"));
            doctor.setSpecialty(rs.getString("specialty"));
            doctor.setIntro(rs.getString("intro"));
            doctor.setRegFee(rs.getBigDecimal("reg_fee"));
            doctor.setStatus(rs.getInt("status"));
            doctor.setCreateTime(rs.getTimestamp("create_time"));
            doctor.setRealName(rs.getString("real_name"));
            doctor.setUsername(rs.getString("username"));
            doctor.setPhone(rs.getString("phone"));
            doctor.setDeptName(rs.getString("dept_name"));
            return doctor;
        }
    };

    public Doctor findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE doc.id = ?", MAPPER, id);
    }

    /** 通过登录账号找到医生档案，用于「医生只能处理自己的号」的归属判断。 */
    public Doctor findByUserId(Integer userId) {
        return queryOne(BASE_SELECT + "WHERE doc.user_id = ?", MAPPER, userId);
    }

    public List<Doctor> findEnabled() {
        return queryList(BASE_SELECT + "WHERE doc.status = 1 AND u.status = 1 ORDER BY doc.dept_id, doc.id", MAPPER);
    }

    public List<Doctor> findByDept(Integer deptId) {
        return queryList(BASE_SELECT + "WHERE doc.dept_id = ? AND doc.status = 1 ORDER BY doc.id", MAPPER, deptId);
    }

    public int insert(Connection conn, Doctor doctor) {
        return insert(conn, "INSERT INTO doctor (user_id, dept_id, title, specialty, intro, reg_fee, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                doctor.getUserId(), doctor.getDeptId(), doctor.getTitle(), doctor.getSpecialty(),
                doctor.getIntro(), doctor.getRegFee(), doctor.getStatus() == null ? 1 : doctor.getStatus());
    }

    public int update(Doctor doctor) {
        return update("UPDATE doctor SET dept_id = ?, title = ?, specialty = ?, intro = ?, "
                        + "reg_fee = ?, status = ? WHERE id = ?",
                doctor.getDeptId(), doctor.getTitle(), doctor.getSpecialty(), doctor.getIntro(),
                doctor.getRegFee(), doctor.getStatus(), doctor.getId());
    }

    public int updateStatus(Integer id, int status) {
        return update("UPDATE doctor SET status = ? WHERE id = ?", status, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM doctor WHERE id = ?", id);
    }

    public long countByDept(Integer deptId) {
        return queryCount("SELECT COUNT(*) FROM doctor WHERE dept_id = ?", deptId);
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM doctor WHERE status = 1");
    }

    public PageResult<Doctor> page(String keyword, Integer deptId, Integer status, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (u.real_name LIKE ? OR doc.specialty LIKE ? OR u.username LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (deptId != null) {
            where.append(" AND doc.dept_id = ?");
            params.add(deptId);
        }
        if (status != null) {
            where.append(" AND doc.status = ?");
            params.add(status);
        }
        long total = queryCount("SELECT COUNT(*) FROM doctor doc JOIN sys_user u ON doc.user_id = u.id" + where,
                params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Doctor> list = new ArrayList<Doctor>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY doc.id LIMIT ?, ?", MAPPER, pageParams.toArray());
        }
        return new PageResult<Doctor>(pageNo, pageSize, total, list);
    }
}
