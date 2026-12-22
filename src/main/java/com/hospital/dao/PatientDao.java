package com.hospital.dao;

import com.hospital.entity.Patient;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 患者数据访问。
 *
 * <p>患者是全系统的核心实体，被挂号、病历、处方、住院、收费引用，
 * 因此删除前由 Service 校验是否存在业务单据。
 */
public class PatientDao extends BaseDao {

    private static final String BASE_SELECT = "SELECT p.id, p.user_id, p.name, p.gender, p.birth_date, p.id_card, "
            + "p.phone, p.address, p.blood_type, p.allergy, p.avatar, p.create_time FROM patient p ";

    private static final RowMapper<Patient> MAPPER = new RowMapper<Patient>() {
        @Override
        public Patient map(ResultSet rs) throws SQLException {
            Patient patient = new Patient();
            patient.setId(rs.getInt("id"));
            int userId = rs.getInt("user_id");
            patient.setUserId(rs.wasNull() ? null : userId);
            patient.setName(rs.getString("name"));
            patient.setGender(rs.getString("gender"));
            patient.setBirthDate(rs.getDate("birth_date"));
            patient.setIdCard(rs.getString("id_card"));
            patient.setPhone(rs.getString("phone"));
            patient.setAddress(rs.getString("address"));
            patient.setBloodType(rs.getString("blood_type"));
            patient.setAllergy(rs.getString("allergy"));
            patient.setAvatar(rs.getString("avatar"));
            patient.setCreateTime(rs.getTimestamp("create_time"));
            return patient;
        }
    };

    public Patient findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE p.id = ?", MAPPER, id);
    }

    public Patient findByUserId(Integer userId) {
        return queryOne(BASE_SELECT + "WHERE p.user_id = ?", MAPPER, userId);
    }

    /** 身份证唯一性校验（编辑时排除自己）。 */
    public boolean existsIdCard(String idCard, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM patient WHERE id_card = ?", idCard) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM patient WHERE id_card = ? AND id <> ?", idCard, excludeId) > 0;
    }

    public int insert(Connection conn, Patient patient) {
        return insert(conn, "INSERT INTO patient (user_id, name, gender, birth_date, id_card, phone, "
                        + "address, blood_type, allergy, avatar) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                patient.getUserId(), patient.getName(), patient.getGender(), patient.getBirthDate(),
                patient.getIdCard(), patient.getPhone(), patient.getAddress(), patient.getBloodType(),
                patient.getAllergy(), patient.getAvatar());
    }

    public int insert(Patient patient) {
        try (Connection conn = com.hospital.util.DBUtil.getConnection()) {
            return insert(conn, patient);
        } catch (SQLException e) {
            throw new com.hospital.exception.DataAccessException("新增患者失败", e);
        }
    }

    public int update(Patient patient) {
        return update("UPDATE patient SET name = ?, gender = ?, birth_date = ?, id_card = ?, phone = ?, "
                        + "address = ?, blood_type = ?, allergy = ? WHERE id = ?",
                patient.getName(), patient.getGender(), patient.getBirthDate(), patient.getIdCard(),
                patient.getPhone(), patient.getAddress(), patient.getBloodType(), patient.getAllergy(),
                patient.getId());
    }

    public int updateAvatar(Integer id, String avatar) {
        return update("UPDATE patient SET avatar = ? WHERE id = ?", avatar, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM patient WHERE id = ?", id);
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM patient");
    }

    public long countRegisteredAccounts() {
        return queryCount("SELECT COUNT(*) FROM patient WHERE user_id IS NOT NULL");
    }

    public PageResult<Patient> page(String keyword, String gender, Boolean hasAccount, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR p.phone LIKE ? OR p.id_card LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (gender != null && !gender.isEmpty()) {
            where.append(" AND p.gender = ?");
            params.add(gender);
        }
        if (hasAccount != null) {
            where.append(hasAccount ? " AND p.user_id IS NOT NULL" : " AND p.user_id IS NULL");
        }
        long total = queryCount("SELECT COUNT(*) FROM patient p" + where, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Patient> list = new ArrayList<Patient>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY p.id DESC LIMIT ?, ?", MAPPER, pageParams.toArray());
        }
        return new PageResult<Patient>(pageNo, pageSize, total, list);
    }

    /**
     * 供 Ajax 联想搜索：按姓名 / 手机号 / 身份证号模糊匹配，限制条数。
     */
    public List<Patient> search(String keyword, int limit) {
        String like = "%" + (keyword == null ? "" : keyword) + "%";
        return queryList(BASE_SELECT + "WHERE p.name LIKE ? OR p.phone LIKE ? OR p.id_card LIKE ? "
                + "ORDER BY p.id DESC LIMIT ?", MAPPER, like, like, like, limit);
    }

    /** 患者是否存在任何业务单据，删除前校验用。 */
    public long countBusinessRefs(Integer patientId) {
        String sql = "SELECT (SELECT COUNT(*) FROM appointment WHERE patient_id = ?) "
                + "+ (SELECT COUNT(*) FROM medical_record WHERE patient_id = ?) "
                + "+ (SELECT COUNT(*) FROM admission WHERE patient_id = ?) "
                + "+ (SELECT COUNT(*) FROM bill WHERE patient_id = ?)";
        return queryCount(sql, patientId, patientId, patientId, patientId);
    }
}
