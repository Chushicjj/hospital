package com.hospital.dao;

import com.hospital.entity.MedicalRecord;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 病历数据访问。
 */
public class MedicalRecordDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT r.id, r.appointment_id, r.patient_id, r.doctor_id, r.chief_complaint, r.diagnosis, "
                    + "r.advice, r.create_time, p.name AS patient_name, p.gender AS patient_gender, "
                    + "p.allergy AS allergy, TIMESTAMPDIFF(YEAR, p.birth_date, CURDATE()) AS patient_age, "
                    + "u.real_name AS doctor_name, d.name AS dept_name, a.appoint_date AS appoint_date "
                    + "FROM medical_record r "
                    + "JOIN patient p ON r.patient_id = p.id "
                    + "JOIN doctor doc ON r.doctor_id = doc.id "
                    + "JOIN sys_user u ON doc.user_id = u.id "
                    + "JOIN department d ON doc.dept_id = d.id "
                    + "JOIN appointment a ON r.appointment_id = a.id ";

    private static final RowMapper<MedicalRecord> MAPPER = new RowMapper<MedicalRecord>() {
        @Override
        public MedicalRecord map(ResultSet rs) throws SQLException {
            MedicalRecord record = new MedicalRecord();
            record.setId(rs.getInt("id"));
            record.setAppointmentId(rs.getInt("appointment_id"));
            record.setPatientId(rs.getInt("patient_id"));
            record.setDoctorId(rs.getInt("doctor_id"));
            record.setChiefComplaint(rs.getString("chief_complaint"));
            record.setDiagnosis(rs.getString("diagnosis"));
            record.setAdvice(rs.getString("advice"));
            record.setCreateTime(rs.getTimestamp("create_time"));
            record.setPatientName(rs.getString("patient_name"));
            record.setPatientGender(rs.getString("patient_gender"));
            record.setPatientAge(rs.getInt("patient_age"));
            record.setDoctorName(rs.getString("doctor_name"));
            record.setDeptName(rs.getString("dept_name"));
            record.setAppointDate(rs.getDate("appoint_date"));
            record.setAllergy(rs.getString("allergy"));
            return record;
        }
    };

    public MedicalRecord findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE r.id = ?", MAPPER, id);
    }

    public MedicalRecord findByAppointmentId(Integer appointmentId) {
        return queryOne(BASE_SELECT + "WHERE r.appointment_id = ?", MAPPER, appointmentId);
    }

    public int insert(Connection conn, MedicalRecord record) {
        return insert(conn, "INSERT INTO medical_record (appointment_id, patient_id, doctor_id, "
                        + "chief_complaint, diagnosis, advice) VALUES (?, ?, ?, ?, ?, ?)",
                record.getAppointmentId(), record.getPatientId(), record.getDoctorId(),
                record.getChiefComplaint(), record.getDiagnosis(), record.getAdvice());
    }

    public int update(MedicalRecord record) {
        return update("UPDATE medical_record SET chief_complaint = ?, diagnosis = ?, advice = ? WHERE id = ?",
                record.getChiefComplaint(), record.getDiagnosis(), record.getAdvice(), record.getId());
    }

    public int delete(Integer id) {
        return update("DELETE FROM medical_record WHERE id = ?", id);
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM medical_record");
    }

    public long countByPatient(Integer patientId) {
        return queryCount("SELECT COUNT(*) FROM medical_record WHERE patient_id = ?", patientId);
    }

    public PageResult<MedicalRecord> page(String keyword, Integer doctorId, Integer patientId,
                                          int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR r.diagnosis LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (doctorId != null) {
            where.append(" AND r.doctor_id = ?");
            params.add(doctorId);
        }
        if (patientId != null) {
            where.append(" AND r.patient_id = ?");
            params.add(patientId);
        }
        String countSql = "SELECT COUNT(*) FROM medical_record r JOIN patient p ON r.patient_id = p.id" + where;
        long total = queryCount(countSql, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<MedicalRecord> list = new ArrayList<MedicalRecord>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY r.create_time DESC LIMIT ?, ?",
                    MAPPER, pageParams.toArray());
        }
        return new PageResult<MedicalRecord>(pageNo, pageSize, total, list);
    }
}
