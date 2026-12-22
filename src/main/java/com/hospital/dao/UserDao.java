package com.hospital.dao;

import com.hospital.entity.User;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 用户表数据访问。
 *
 * <p>所有方法都是参数化的；分页采用「先 count 再 limit」的方式，
 * 总数与列表在同一套 where 条件下计算，保证分页条上的总条数准确。
 */
public class UserDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT u.id, u.username, u.password_hash, u.salt, u.real_name, u.role, u.dept_id, "
                    + "u.phone, u.email, u.avatar, u.status, u.last_login, u.create_time, "
                    + "u.failed_count, u.failed_date, u.security_question, u.security_answer, u.security_salt, "
                    + "d.name AS dept_name "
                    + "FROM sys_user u LEFT JOIN department d ON u.dept_id = d.id ";

    private static final RowMapper<User> MAPPER = new RowMapper<User>() {
        @Override
        public User map(ResultSet rs) throws SQLException {
            User user = new User();
            user.setId(rs.getInt("id"));
            user.setUsername(rs.getString("username"));
            user.setPasswordHash(rs.getString("password_hash"));
            user.setSalt(rs.getString("salt"));
            user.setRealName(rs.getString("real_name"));
            user.setRole(rs.getString("role"));
            int deptId = rs.getInt("dept_id");
            user.setDeptId(rs.wasNull() ? null : deptId);
            user.setDeptName(rs.getString("dept_name"));
            user.setPhone(rs.getString("phone"));
            user.setEmail(rs.getString("email"));
            user.setAvatar(rs.getString("avatar"));
            user.setStatus(rs.getInt("status"));
            user.setLastLogin(rs.getTimestamp("last_login"));
            user.setCreateTime(rs.getTimestamp("create_time"));
            user.setFailedCount(rs.getInt("failed_count"));
            user.setFailedDate(rs.getDate("failed_date"));
            user.setSecurityQuestion(rs.getString("security_question"));
            user.setSecurityAnswer(rs.getString("security_answer"));
            user.setSecuritySalt(rs.getString("security_salt"));
            return user;
        }
    };

    public User findByUsername(String username) {
        return queryOne(BASE_SELECT + "WHERE u.username = ?", MAPPER, username);
    }

    public User findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE u.id = ?", MAPPER, id);
    }

    /** 用户名是否已被占用（编辑时排除自己）。 */
    public boolean existsUsername(String username, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM sys_user WHERE username = ?", username) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM sys_user WHERE username = ? AND id <> ?",
                username, excludeId) > 0;
    }

    /** 新增用户，返回主键；外部传入连接以参与事务（建医生档案）。 */
    public int insert(Connection conn, User user) {
        String sql = "INSERT INTO sys_user (username, password_hash, salt, real_name, role, dept_id, "
                + "phone, email, avatar, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        return insert(conn, sql, user.getUsername(), user.getPasswordHash(), user.getSalt(),
                user.getRealName(), user.getRole(), user.getDeptId(), user.getPhone(), user.getEmail(),
                user.getAvatar(), user.getStatus() == null ? 1 : user.getStatus());
    }

    /** 单连接新增（非事务场景，例如管理员新建护士账号）。 */
    public int insert(User user) {
        try (Connection conn = com.hospital.util.DBUtil.getConnection()) {
            return insert(conn, user);
        } catch (java.sql.SQLException e) {
            throw new com.hospital.exception.DataAccessException("新增用户失败", e);
        }
    }

    /** 不涉及账号密码的普通资料更新。 */
    public int update(User user) {
        String sql = "UPDATE sys_user SET username = ?, real_name = ?, role = ?, dept_id = ?, phone = ?, "
                + "email = ?, status = ? WHERE id = ?";
        return update(sql, user.getUsername(), user.getRealName(), user.getRole(), user.getDeptId(),
                user.getPhone(), user.getEmail(), user.getStatus(), user.getId());
    }

    public int updateAvatar(Integer id, String avatar) {
        return update("UPDATE sys_user SET avatar = ? WHERE id = ?", avatar, id);
    }

    public int updatePassword(Integer id, String passwordHash, String salt) {
        return update("UPDATE sys_user SET password_hash = ?, salt = ? WHERE id = ?", passwordHash, salt, id);
    }

    public int updateLastLogin(Integer id, Date time) {
        return update("UPDATE sys_user SET last_login = ? WHERE id = ?", time, id);
    }

    /**
     * 记录一次登录失败：同一天累加，跨天则从 1 重新计数。
     *
     * <p>用一条 UPDATE 完成判断与累加，避免「先查后改」在并发下丢计数。
     */
    public int recordLoginFail(String username) {
        return update("UPDATE sys_user SET failed_count = IF(failed_date = CURDATE(), failed_count + 1, 1), "
                + "failed_date = CURDATE() WHERE username = ?", username);
    }

    /** 登录成功后清零当日失败次数。 */
    public int resetLoginFail(Integer id) {
        return update("UPDATE sys_user SET failed_count = 0, failed_date = NULL WHERE id = ?", id);
    }

    /** 保存/修改密保问题与答案哈希（答案使用独立盐）。 */
    public int updateSecurity(Integer id, String question, String answerHash, String answerSalt) {
        return update("UPDATE sys_user SET security_question = ?, security_answer = ?, security_salt = ? WHERE id = ?",
                question, answerHash, answerSalt, id);
    }

    public int updateStatus(Integer id, int status) {
        return update("UPDATE sys_user SET status = ? WHERE id = ?", status, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM sys_user WHERE id = ?", id);
    }

    /**
     * 分页查询用户。
     *
     * @param keyword 用户名/姓名模糊匹配
     */
    public PageResult<User> page(String keyword, String role, Integer status, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (u.username LIKE ? OR u.real_name LIKE ? OR u.phone LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (role != null && !role.isEmpty()) {
            where.append(" AND u.role = ?");
            params.add(role);
        }
        if (status != null) {
            where.append(" AND u.status = ?");
            params.add(status);
        }
        long total = queryCount("SELECT COUNT(*) FROM sys_user u" + where, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<User> list = new ArrayList<User>();
        if (total > 0) {
            String sql = BASE_SELECT + where + " ORDER BY u.id DESC LIMIT ?, ?";
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(sql, MAPPER, pageParams.toArray());
        }
        return new PageResult<User>(pageNo, pageSize, total, list);
    }

    /** 按角色取用户，供下拉选择（如选择医生账号）。 */
    public List<User> listByRole(String role) {
        return queryList(BASE_SELECT + "WHERE u.role = ? AND u.status = 1 ORDER BY u.real_name", MAPPER, role);
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM sys_user WHERE role <> 'PATIENT'");
    }

    /** 按角色统计账号数（如统计可用管理员数量，防止全部被禁用）。 */
    public long countByRole(String role, Integer status) {
        if (status == null) {
            return queryCount("SELECT COUNT(*) FROM sys_user WHERE role = ?", role);
        }
        return queryCount("SELECT COUNT(*) FROM sys_user WHERE role = ? AND status = ?", role, status);
    }
}
