package com.hospital.dao;

import com.hospital.entity.Bill;
import com.hospital.util.PageResult;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 收费单数据访问。
 */
public class BillDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT b.id, b.bill_no, b.patient_id, b.biz_type, b.biz_id, b.amount, b.pay_method, "
                    + "b.status, b.operator_id, b.pay_time, b.create_time, p.name AS patient_name, "
                    + "u.real_name AS operator_name "
                    + "FROM bill b "
                    + "JOIN patient p ON b.patient_id = p.id "
                    + "LEFT JOIN sys_user u ON b.operator_id = u.id ";

    private static final RowMapper<Bill> MAPPER = new RowMapper<Bill>() {
        @Override
        public Bill map(ResultSet rs) throws SQLException {
            Bill bill = new Bill();
            bill.setId(rs.getInt("id"));
            bill.setBillNo(rs.getString("bill_no"));
            bill.setPatientId(rs.getInt("patient_id"));
            bill.setBizType(rs.getString("biz_type"));
            bill.setBizId(rs.getInt("biz_id"));
            bill.setAmount(rs.getBigDecimal("amount"));
            bill.setPayMethod(rs.getString("pay_method"));
            bill.setStatus(rs.getString("status"));
            int operatorId = rs.getInt("operator_id");
            bill.setOperatorId(rs.wasNull() ? null : operatorId);
            bill.setPayTime(rs.getTimestamp("pay_time"));
            bill.setCreateTime(rs.getTimestamp("create_time"));
            bill.setPatientName(rs.getString("patient_name"));
            bill.setOperatorName(rs.getString("operator_name"));
            return bill;
        }
    };

    public Bill findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE b.id = ?", MAPPER, id);
    }

    public int insert(Connection conn, Bill bill) {
        return insert(conn, "INSERT INTO bill (bill_no, patient_id, biz_type, biz_id, amount, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?)",
                bill.getBillNo(), bill.getPatientId(), bill.getBizType(), bill.getBizId(),
                bill.getAmount(), bill.getStatus());
    }

    /** 缴费：只有待缴费状态才允许改为已缴费。 */
    public int pay(Integer id, String payMethod, Integer operatorId, Date payTime) {
        return update("UPDATE bill SET status = 'PAID', pay_method = ?, operator_id = ?, pay_time = ? "
                + "WHERE id = ? AND status = 'UNPAID'", payMethod, operatorId, payTime, id);
    }

    /** 退费：只有已缴费状态才允许退费。 */
    public int refund(Integer id, Integer operatorId) {
        return update("UPDATE bill SET status = 'REFUNDED', operator_id = ? "
                + "WHERE id = ? AND status = 'PAID'", operatorId, id);
    }

    /** 事务内退费，与业务单据状态回滚/库存回退保持原子性。 */
    public int refund(Connection conn, Integer id, Integer operatorId) {
        return update(conn, "UPDATE bill SET status = 'REFUNDED', operator_id = ? "
                + "WHERE id = ? AND status = 'PAID'", operatorId, id);
    }

    /** 取消挂号时，将未缴费单作废；与挂号状态在同一事务中更新。 */
    public int cancelUnpaidRegistration(Connection conn, Integer appointmentId, Integer operatorId) {
        return update(conn, "UPDATE bill SET status = 'CANCELLED', operator_id = ? "
                + "WHERE biz_type = 'REG' AND biz_id = ? AND status = 'UNPAID'", operatorId, appointmentId);
    }

    /** 取消已缴费挂号时同步退费，保留原缴费时间与方式作为审计依据。 */
    public int refundPaidRegistration(Connection conn, Integer appointmentId, Integer operatorId) {
        return update(conn, "UPDATE bill SET status = 'REFUNDED', operator_id = ? "
                + "WHERE biz_type = 'REG' AND biz_id = ? AND status = 'PAID'", operatorId, appointmentId);
    }

    public long countUnpaid() {
        return queryCount("SELECT COUNT(*) FROM bill WHERE status = 'UNPAID'");
    }

    /** 某业务单据是否已有已缴费记录，用于阻止删除仍具财务效力的记录。 */
    public long countPaidByBiz(String bizType, Integer bizId) {
        return queryCount("SELECT COUNT(*) FROM bill WHERE biz_type = ? AND biz_id = ? AND status = 'PAID'",
                bizType, bizId);
    }

    /** 删除某业务单据关联的未缴费/已作废收费单；与删除业务记录在同一事务中执行。 */
    public int deleteByBiz(Connection conn, String bizType, Integer bizId) {
        return update(conn, "DELETE FROM bill WHERE biz_type = ? AND biz_id = ? AND status <> 'PAID'",
                bizType, bizId);
    }

    public BigDecimal sumByStatus(String status) {
        return queryAmount("SELECT IFNULL(SUM(amount), 0) FROM bill WHERE status = ?", status);
    }

    public BigDecimal sumPaidToday() {
        return queryAmount("SELECT IFNULL(SUM(amount), 0) FROM bill WHERE status = 'PAID' AND DATE(pay_time) = CURDATE()");
    }

    public long countByPatient(Integer patientId) {
        return queryCount("SELECT COUNT(*) FROM bill WHERE patient_id = ?", patientId);
    }

    public PageResult<Bill> page(String keyword, String status, String bizType, Integer patientId,
                                 int pageNo, int pageSize) {
        return page(keyword, status, bizType, null, patientId, pageNo, pageSize);
    }

    /** 支持按实际缴费日期筛选，供首页“今日实收”下钻。 */
    public PageResult<Bill> page(String keyword, String status, String bizType, Date payDate,
                                 Integer patientId, int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (p.name LIKE ? OR b.bill_no LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isEmpty()) {
            where.append(" AND b.status = ?");
            params.add(status);
        }
        if (bizType != null && !bizType.isEmpty()) {
            where.append(" AND b.biz_type = ?");
            params.add(bizType);
        }
        if (payDate != null) {
            where.append(" AND DATE(b.pay_time) = ?");
            params.add(new java.sql.Date(payDate.getTime()));
        }
        if (patientId != null) {
            where.append(" AND b.patient_id = ?");
            params.add(patientId);
        }
        long total = queryCount("SELECT COUNT(*) FROM bill b JOIN patient p ON b.patient_id = p.id" + where,
                params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Bill> list = new ArrayList<Bill>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY b.status = 'UNPAID' DESC, b.id DESC LIMIT ?, ?",
                    MAPPER, pageParams.toArray());
        }
        return new PageResult<Bill>(pageNo, pageSize, total, list);
    }
}
