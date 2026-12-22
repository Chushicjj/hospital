package com.hospital.dao;

import com.hospital.entity.Appointment;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 挂号预约数据访问。
 */
public class AppointmentDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT a.id, a.patient_id, a.doctor_id, a.appoint_date, a.time_slot, a.symptom, a.fee, "
                    + "a.status, a.create_time, p.name AS patient_name, p.gender AS patient_gender, "
                    + "u.real_name AS doctor_name, d.name AS dept_name "
                    + "FROM appointment a "
                    + "JOIN patient p ON a.patient_id = p.id "
                    + "JOIN doctor doc ON a.doctor_id = doc.id "
                    + "JOIN sys_user u ON doc.user_id = u.id "
                    + "JOIN department d ON doc.dept_id = d.id ";

    private static final RowMapper<Appointment> MAPPER = new RowMapper<Appointment>() {
        @Override
        public Appointment map(ResultSet rs) throws SQLException {
            Appointment appt = new Appointment();
            appt.setId(rs.getInt("id"));
            appt.setPatientId(rs.getInt("patient_id"));
            appt.setDoctorId(rs.getInt("doctor_id"));
            appt.setAppointDate(rs.getDate("appoint_date"));
            appt.setTimeSlot(rs.getString("time_slot"));
            appt.setSymptom(rs.getString("symptom"));
            appt.setFee(rs.getBigDecimal("fee"));
            appt.setStatus(rs.getString("status"));
            appt.setCreateTime(rs.getTimestamp("create_time"));
            appt.setPatientName(rs.getString("patient_name"));
            appt.setPatientGender(rs.getString("patient_gender"));
            appt.setDoctorName(rs.getString("doctor_name"));
            appt.setDeptName(rs.getString("dept_name"));
            return appt;
        }
    };

    public Appointment findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE a.id = ?", MAPPER, id);
    }

    public int insert(Connection conn, Appointment appt) {
        return insert(conn, "INSERT INTO appointment (patient_id, doctor_id, appoint_date, time_slot, "
                        + "symptom, fee, status) VALUES (?, ?, ?, ?, ?, ?, ?)",
                appt.getPatientId(), appt.getDoctorId(), appt.getAppointDate(), appt.getTimeSlot(),
                appt.getSymptom(), appt.getFee(), appt.getStatus());
    }

    public int updateStatus(Connection conn, Integer id, String status) {
        // 接诊和取消都必须从待就诊状态流转，避免并发操作互相覆盖。
        return update(conn, "UPDATE appointment SET status = ? WHERE id = ? AND status = 'BOOKED'", status, id);
    }

    public int updateStatus(Integer id, String status) {
        return update("UPDATE appointment SET status = ? WHERE id = ?", status, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM appointment WHERE id = ?", id);
    }

    public int delete(Connection conn, Integer id) {
        return update(conn, "DELETE FROM appointment WHERE id = ?", id);
    }

    /** 同一患者同一医生同一时段不允许重复挂号（数据库唯一索引 + 这里给出友好提示）。 */
    public boolean existsDuplicate(Integer patientId, Integer doctorId, Date appointDate, String timeSlot) {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE patient_id = ? AND doctor_id = ? "
                        + "AND appoint_date = ? AND time_slot = ? AND status <> 'CANCELLED'",
                patientId, doctorId, new java.sql.Date(appointDate.getTime()), timeSlot) > 0;
    }

    public long countToday() {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE appoint_date = CURDATE()");
    }

    /** 今日仍处于指定状态的挂号量，供工作台待办使用。 */
    public long countTodayByStatus(String status) {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE appoint_date = CURDATE() AND status = ?", status);
    }

    public long countByStatus(String status) {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE status = ?", status);
    }

    public long countByPatient(Integer patientId) {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE patient_id = ?", patientId);
    }

    public long countByDoctor(Integer doctorId) {
        return queryCount("SELECT COUNT(*) FROM appointment WHERE doctor_id = ?", doctorId);
    }

    public PageResult<Appointment> page(String keyword, Integer doctorId, String status, Date date,
                                        Integer patientId, int pageNo, int pageSize) {
        return page(keyword, doctorId, null, status, date, patientId, pageNo, pageSize);
    }

    /** 科室筛选用于首页图表下钻，医生/患者的数据范围仍由 Service 限定。 */
    public PageResult<Appointment> page(String keyword, Integer doctorId, Integer deptId, String status,
                                        Date date, Integer patientId, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR u.real_name LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (doctorId != null) {
            where.append(" AND a.doctor_id = ?");
            params.add(doctorId);
        }
        if (deptId != null) {
            where.append(" AND doc.dept_id = ?");
            params.add(deptId);
        }
        if (status != null && !status.isEmpty()) {
            where.append(" AND a.status = ?");
            params.add(status);
        }
        if (date != null) {
            where.append(" AND a.appoint_date = ?");
            params.add(new java.sql.Date(date.getTime()));
        }
        if (patientId != null) {
            where.append(" AND a.patient_id = ?");
            params.add(patientId);
        }
        String countSql = "SELECT COUNT(*) FROM appointment a JOIN patient p ON a.patient_id = p.id "
                + "JOIN doctor doc ON a.doctor_id = doc.id JOIN sys_user u ON doc.user_id = u.id" + where;
        long total = queryCount(countSql, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Appointment> list = new ArrayList<Appointment>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY a.appoint_date DESC, a.id DESC LIMIT ?, ?",
                    MAPPER, pageParams.toArray());
        }
        return new PageResult<Appointment>(pageNo, pageSize, total, list);
    }
}
