package com.hospital.dao;

import com.hospital.entity.Admission;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 住院记录数据访问。
 */
public class AdmissionDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT ad.id, ad.patient_id, ad.dept_id, ad.doctor_id, ad.bed_no, ad.diagnosis, "
                    + "ad.admit_time, ad.discharge_time, ad.deposit, ad.status, "
                    + "p.name AS patient_name, u.real_name AS doctor_name, d.name AS dept_name, "
                    + "DATEDIFF(IFNULL(ad.discharge_time, NOW()), ad.admit_time) AS days "
                    + "FROM admission ad "
                    + "JOIN patient p ON ad.patient_id = p.id "
                    + "JOIN doctor doc ON ad.doctor_id = doc.id "
                    + "JOIN sys_user u ON doc.user_id = u.id "
                    + "JOIN department d ON ad.dept_id = d.id ";

    private static final RowMapper<Admission> MAPPER = new RowMapper<Admission>() {
        @Override
        public Admission map(ResultSet rs) throws SQLException {
            Admission admission = new Admission();
            admission.setId(rs.getInt("id"));
            admission.setPatientId(rs.getInt("patient_id"));
            admission.setDeptId(rs.getInt("dept_id"));
            admission.setDoctorId(rs.getInt("doctor_id"));
            admission.setBedNo(rs.getString("bed_no"));
            admission.setDiagnosis(rs.getString("diagnosis"));
            admission.setAdmitTime(rs.getTimestamp("admit_time"));
            admission.setDischargeTime(rs.getTimestamp("discharge_time"));
            admission.setDeposit(rs.getBigDecimal("deposit"));
            admission.setStatus(rs.getString("status"));
            admission.setPatientName(rs.getString("patient_name"));
            admission.setDoctorName(rs.getString("doctor_name"));
            admission.setDeptName(rs.getString("dept_name"));
            admission.setDays(rs.getLong("days"));
            return admission;
        }
    };

    public Admission findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE ad.id = ?", MAPPER, id);
    }

    public int insert(Connection conn, Admission admission) {
        return insert(conn, "INSERT INTO admission (patient_id, dept_id, doctor_id, bed_no, diagnosis, "
                        + "admit_time, deposit, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                admission.getPatientId(), admission.getDeptId(), admission.getDoctorId(),
                admission.getBedNo(), admission.getDiagnosis(),
                admission.getAdmitTime() == null ? new Date() : admission.getAdmitTime(),
                admission.getDeposit(), admission.getStatus());
    }

    public int discharge(Connection conn, Integer id, Date dischargeTime) {
        return update(conn, "UPDATE admission SET status = 'DISCHARGED', discharge_time = ? "
                + "WHERE id = ? AND status = 'IN_HOSPITAL'", dischargeTime, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM admission WHERE id = ?", id);
    }

    /** 床位是否已被在院患者占用。 */
    public boolean existsBedOccupied(String bedNo, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM admission WHERE bed_no = ? AND status = 'IN_HOSPITAL'",
                    bedNo) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM admission WHERE bed_no = ? AND status = 'IN_HOSPITAL' "
                + "AND id <> ?", bedNo, excludeId) > 0;
    }

    /** 患者是否已在院，避免重复登记住院。 */
    public boolean existsInHospital(Integer patientId) {
        return queryCount("SELECT COUNT(*) FROM admission WHERE patient_id = ? AND status = 'IN_HOSPITAL'",
                patientId) > 0;
    }

    public long countInHospital() {
        return queryCount("SELECT COUNT(*) FROM admission WHERE status = 'IN_HOSPITAL'");
    }

    public long countByPatient(Integer patientId) {
        return queryCount("SELECT COUNT(*) FROM admission WHERE patient_id = ?", patientId);
    }

    public long countByDoctor(Integer doctorId) {
        return queryCount("SELECT COUNT(*) FROM admission WHERE doctor_id = ?", doctorId);
    }

    public PageResult<Admission> page(String keyword, String status, Integer deptId, Integer patientId,
                                      int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR ad.bed_no LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isEmpty()) {
            where.append(" AND ad.status = ?");
            params.add(status);
        }
        if (deptId != null) {
            where.append(" AND ad.dept_id = ?");
            params.add(deptId);
        }
        if (patientId != null) {
            where.append(" AND ad.patient_id = ?");
            params.add(patientId);
        }
        long total = queryCount("SELECT COUNT(*) FROM admission ad JOIN patient p ON ad.patient_id = p.id" + where,
                params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Admission> list = new ArrayList<Admission>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY ad.status = 'IN_HOSPITAL' DESC, ad.id DESC LIMIT ?, ?",
                    MAPPER, pageParams.toArray());
        }
        return new PageResult<Admission>(pageNo, pageSize, total, list);
    }
}
