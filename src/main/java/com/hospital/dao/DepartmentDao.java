package com.hospital.dao;

import com.hospital.entity.Department;
import com.hospital.util.PageResult;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 科室数据访问。
 *
 * <p>列表查询顺带统计在岗医生数（关联子查询），避免页面二次查询。
 */
public class DepartmentDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT d.id, d.code, d.name, d.location, d.phone, d.description, d.status, d.create_time, "
                    + "(SELECT COUNT(*) FROM doctor doc WHERE doc.dept_id = d.id AND doc.status = 1) AS doctor_count "
                    + "FROM department d ";

    private static final RowMapper<Department> MAPPER = new RowMapper<Department>() {
        @Override
        public Department map(ResultSet rs) throws SQLException {
            Department dept = new Department();
            dept.setId(rs.getInt("id"));
            dept.setCode(rs.getString("code"));
            dept.setName(rs.getString("name"));
            dept.setLocation(rs.getString("location"));
            dept.setPhone(rs.getString("phone"));
            dept.setDescription(rs.getString("description"));
            dept.setStatus(rs.getInt("status"));
            dept.setCreateTime(rs.getTimestamp("create_time"));
            dept.setDoctorCount(rs.getInt("doctor_count"));
            return dept;
        }
    };

    public List<Department> findAll() {
        return queryList(BASE_SELECT + "ORDER BY d.id", MAPPER);
    }

    public List<Department> findEnabled() {
        return queryList(BASE_SELECT + "WHERE d.status = 1 ORDER BY d.id", MAPPER);
    }

    public Department findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE d.id = ?", MAPPER, id);
    }

    public boolean existsCode(String code, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM department WHERE code = ?", code) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM department WHERE code = ? AND id <> ?", code, excludeId) > 0;
    }

    public boolean existsName(String name, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM department WHERE name = ?", name) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM department WHERE name = ? AND id <> ?", name, excludeId) > 0;
    }

    public int insert(Department dept) {
        return insert("INSERT INTO department (code, name, location, phone, description, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                dept.getCode(), dept.getName(), dept.getLocation(), dept.getPhone(),
                dept.getDescription(), dept.getStatus());
    }

    public int update(Department dept) {
        return update("UPDATE department SET code = ?, name = ?, location = ?, phone = ?, "
                        + "description = ?, status = ? WHERE id = ?",
                dept.getCode(), dept.getName(), dept.getLocation(), dept.getPhone(),
                dept.getDescription(), dept.getStatus(), dept.getId());
    }

    public int delete(Integer id) {
        return update("DELETE FROM department WHERE id = ?", id);
    }

    public int updateStatus(Integer id, int status) {
        return update("UPDATE department SET status = ? WHERE id = ?", status, id);
    }

    /** 该科室下仍在岗的医生数量，删除前校验用。 */
    public long countDoctors(Integer deptId) {
        return queryCount("SELECT COUNT(*) FROM doctor WHERE dept_id = ?", deptId);
    }

    /** 该科室的在院患者数量，删除前校验用。 */
    public long countInHospitalPatients(Integer deptId) {
        return queryCount("SELECT COUNT(*) FROM admission WHERE dept_id = ? AND status = 'IN_HOSPITAL'", deptId);
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM department");
    }

    public PageResult<Department> page(String keyword, Integer status, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (d.name LIKE ? OR d.code LIKE ? OR d.location LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null) {
            where.append(" AND d.status = ?");
            params.add(status);
        }
        long total = queryCount("SELECT COUNT(*) FROM department d" + where, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Department> list = new ArrayList<Department>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY d.id LIMIT ?, ?", MAPPER, pageParams.toArray());
        }
        return new PageResult<Department>(pageNo, pageSize, total, list);
    }
}
