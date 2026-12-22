package com.hospital.dao;

import com.hospital.entity.Prescription;
import com.hospital.entity.PrescriptionItem;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 处方主表与明细的数据访问。
 *
 * <p>写入方法全部接收外部 {@link Connection}，因为开处方必须在
 * {@code DBUtil.inTransaction} 里一次完成主表、明细、库存、收费单四步写入。
 */
public class PrescriptionDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT pr.id, pr.record_id, pr.patient_id, pr.doctor_id, pr.total_amount, pr.status, "
                    + "pr.create_time, p.name AS patient_name, u.real_name AS doctor_name, "
                    + "d.name AS dept_name, r.diagnosis AS diagnosis "
                    + "FROM prescription pr "
                    + "JOIN patient p ON pr.patient_id = p.id "
                    + "JOIN doctor doc ON pr.doctor_id = doc.id "
                    + "JOIN sys_user u ON doc.user_id = u.id "
                    + "JOIN department d ON doc.dept_id = d.id "
                    + "JOIN medical_record r ON pr.record_id = r.id ";

    private static final RowMapper<Prescription> MAPPER = new RowMapper<Prescription>() {
        @Override
        public Prescription map(ResultSet rs) throws SQLException {
            Prescription prescription = new Prescription();
            prescription.setId(rs.getInt("id"));
            prescription.setRecordId(rs.getInt("record_id"));
            prescription.setPatientId(rs.getInt("patient_id"));
            prescription.setDoctorId(rs.getInt("doctor_id"));
            prescription.setTotalAmount(rs.getBigDecimal("total_amount"));
            prescription.setStatus(rs.getString("status"));
            prescription.setCreateTime(rs.getTimestamp("create_time"));
            prescription.setPatientName(rs.getString("patient_name"));
            prescription.setDoctorName(rs.getString("doctor_name"));
            prescription.setDeptName(rs.getString("dept_name"));
            prescription.setDiagnosis(rs.getString("diagnosis"));
            return prescription;
        }
    };

    private static final RowMapper<PrescriptionItem> ITEM_MAPPER = new RowMapper<PrescriptionItem>() {
        @Override
        public PrescriptionItem map(ResultSet rs) throws SQLException {
            PrescriptionItem item = new PrescriptionItem();
            item.setId(rs.getInt("id"));
            item.setPrescriptionId(rs.getInt("prescription_id"));
            item.setMedicineId(rs.getInt("medicine_id"));
            item.setQuantity(rs.getInt("quantity"));
            item.setDosage(rs.getString("dosage"));
            item.setUnitPrice(rs.getBigDecimal("unit_price"));
            item.setAmount(rs.getBigDecimal("amount"));
            item.setMedicineName(rs.getString("medicine_name"));
            item.setSpec(rs.getString("spec"));
            item.setUnit(rs.getString("unit"));
            return item;
        }
    };

    private static final String ITEM_SELECT =
            "SELECT i.id, i.prescription_id, i.medicine_id, i.quantity, i.dosage, i.unit_price, i.amount, "
                    + "m.name AS medicine_name, m.spec AS spec, m.unit AS unit "
                    + "FROM prescription_item i JOIN medicine m ON i.medicine_id = m.id ";

    public Prescription findById(Integer id) {
        Prescription prescription = queryOne(BASE_SELECT + "WHERE pr.id = ?", MAPPER, id);
        if (prescription != null) {
            prescription.setItems(findItems(id));
        }
        return prescription;
    }

    public List<PrescriptionItem> findItems(Integer prescriptionId) {
        return queryList(ITEM_SELECT + "WHERE i.prescription_id = ? ORDER BY i.id", ITEM_MAPPER, prescriptionId);
    }

    public int insert(Connection conn, Prescription prescription) {
        return insert(conn, "INSERT INTO prescription (record_id, patient_id, doctor_id, total_amount, status) "
                        + "VALUES (?, ?, ?, ?, ?)",
                prescription.getRecordId(), prescription.getPatientId(), prescription.getDoctorId(),
                prescription.getTotalAmount(), prescription.getStatus());
    }

    public int batchInsertItems(Connection conn, List<PrescriptionItem> items) {
        String sql = "INSERT INTO prescription_item (prescription_id, medicine_id, quantity, dosage, "
                + "unit_price, amount) VALUES (?, ?, ?, ?, ?, ?)";
        List<Object[]> batch = new ArrayList<Object[]>();
        for (PrescriptionItem item : items) {
            batch.add(new Object[]{item.getPrescriptionId(), item.getMedicineId(), item.getQuantity(),
                    item.getDosage(), item.getUnitPrice(), item.getAmount()});
        }
        int[] rows = batchUpdate(conn, sql, batch);
        int total = 0;
        for (int row : rows) {
            total += Math.max(row, 0);
        }
        return total;
    }

    public int updateStatus(Connection conn, Integer id, String status) {
        // 只允许待发药处方流转为已发药/已退费，防止并发请求覆盖终态。
        return update(conn, "UPDATE prescription SET status = ? WHERE id = ? AND status = 'ISSUED'", status, id);
    }

    /** 同一份病历是否已经开过处方，避免重复开方。 */
    public long countByRecord(Integer recordId) {
        return queryCount("SELECT COUNT(*) FROM prescription WHERE record_id = ?", recordId);
    }

    public List<Prescription> findByRecord(Integer recordId) {
        List<Prescription> list = queryList(BASE_SELECT + "WHERE pr.record_id = ? ORDER BY pr.id DESC",
                MAPPER, recordId);
        for (Prescription prescription : list) {
            prescription.setItems(findItems(prescription.getId()));
        }
        return list;
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM prescription");
    }

    public long countByDoctor(Integer doctorId) {
        return queryCount("SELECT COUNT(*) FROM prescription WHERE doctor_id = ?", doctorId);
    }

    public PageResult<Prescription> page(String keyword, Integer patientId, Integer doctorId, String status,
                                         int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR r.diagnosis LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (patientId != null) {
            where.append(" AND pr.patient_id = ?");
            params.add(patientId);
        }
        if (doctorId != null) {
            where.append(" AND pr.doctor_id = ?");
            params.add(doctorId);
        }
        if (status != null && !status.isEmpty()) {
            where.append(" AND pr.status = ?");
            params.add(status);
        }
        String countSql = "SELECT COUNT(*) FROM prescription pr JOIN patient p ON pr.patient_id = p.id "
                + "JOIN medical_record r ON pr.record_id = r.id" + where;
        long total = queryCount(countSql, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Prescription> list = new ArrayList<Prescription>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY pr.id DESC LIMIT ?, ?", MAPPER, pageParams.toArray());
        }
        return new PageResult<Prescription>(pageNo, pageSize, total, list);
    }
}
