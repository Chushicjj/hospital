package com.hospital.dao;

import com.hospital.entity.Medicine;
import com.hospital.util.PageResult;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 药品与库存数据访问。
 *
 * <p>扣库存使用「UPDATE ... WHERE stock >= ?」的原子写法：
 * 并发开方时由数据库保证不会扣成负数，返回 0 行即代表库存不足。
 */
public class MedicineDao extends BaseDao {

    private static final String BASE_SELECT = "SELECT m.id, m.code, m.name, m.spec, m.unit, m.price, m.stock, "
            + "m.warn_stock, m.category, m.status, m.create_time FROM medicine m ";

    private static final RowMapper<Medicine> MAPPER = new RowMapper<Medicine>() {
        @Override
        public Medicine map(ResultSet rs) throws SQLException {
            Medicine medicine = new Medicine();
            medicine.setId(rs.getInt("id"));
            medicine.setCode(rs.getString("code"));
            medicine.setName(rs.getString("name"));
            medicine.setSpec(rs.getString("spec"));
            medicine.setUnit(rs.getString("unit"));
            medicine.setPrice(rs.getBigDecimal("price"));
            medicine.setStock(rs.getInt("stock"));
            medicine.setWarnStock(rs.getInt("warn_stock"));
            medicine.setCategory(rs.getString("category"));
            medicine.setStatus(rs.getInt("status"));
            medicine.setCreateTime(rs.getTimestamp("create_time"));
            return medicine;
        }
    };

    public Medicine findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE m.id = ?", MAPPER, id);
    }

    public Medicine findById(Connection conn, Integer id) {
        return queryOne(conn, BASE_SELECT + "WHERE m.id = ?", MAPPER, id);
    }

    public List<Medicine> findEnabled() {
        return queryList(BASE_SELECT + "WHERE m.status = 1 ORDER BY m.name", MAPPER);
    }

    public List<String> listCategories() {
        // 用 DISTINCT 而不是 GROUP BY：MySQL 8 默认开启 ONLY_FULL_GROUP_BY，
        // 原先 SELECT 整行再按 category 分组会被拒绝；这里只需要分类名本身。
        return queryList("SELECT DISTINCT m.category FROM medicine m WHERE m.category IS NOT NULL "
                + "ORDER BY m.category", new RowMapper<String>() {
            @Override
            public String map(ResultSet rs) throws SQLException {
                return rs.getString(1);
            }
        });
    }

    public boolean existsCode(String code, Integer excludeId) {
        if (excludeId == null) {
            return queryCount("SELECT COUNT(*) FROM medicine WHERE code = ?", code) > 0;
        }
        return queryCount("SELECT COUNT(*) FROM medicine WHERE code = ? AND id <> ?", code, excludeId) > 0;
    }

    public int insert(Medicine medicine) {
        return insert("INSERT INTO medicine (code, name, spec, unit, price, stock, warn_stock, category, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                medicine.getCode(), medicine.getName(), medicine.getSpec(), medicine.getUnit(),
                medicine.getPrice(), medicine.getStock(), medicine.getWarnStock(),
                medicine.getCategory(), medicine.getStatus());
    }

    public int update(Medicine medicine) {
        return update("UPDATE medicine SET code = ?, name = ?, spec = ?, unit = ?, price = ?, "
                        + "warn_stock = ?, category = ?, status = ? WHERE id = ?",
                medicine.getCode(), medicine.getName(), medicine.getSpec(), medicine.getUnit(),
                medicine.getPrice(), medicine.getWarnStock(), medicine.getCategory(),
                medicine.getStatus(), medicine.getId());
    }

    public int updateStock(Integer id, int stock) {
        return update("UPDATE medicine SET stock = ? WHERE id = ?", stock, id);
    }

    public int delete(Integer id) {
        return update("DELETE FROM medicine WHERE id = ?", id);
    }

    /**
     * 原子扣减库存；返回 0 表示库存不足或药品不存在。
     */
    public int deductStock(Connection conn, Integer medicineId, int quantity) {
        return update(conn, "UPDATE medicine SET stock = stock - ? "
                + "WHERE id = ? AND status = 1 AND stock >= ?", quantity, medicineId, quantity);
    }

    public int restoreStock(Connection conn, Integer medicineId, int quantity) {
        return update(conn, "UPDATE medicine SET stock = stock + ? WHERE id = ?", quantity, medicineId);
    }

    public long countLowStock() {
        return queryCount("SELECT COUNT(*) FROM medicine WHERE status = 1 AND stock <= warn_stock");
    }

    public long countAll() {
        return queryCount("SELECT COUNT(*) FROM medicine");
    }

    /** 药品是否被处方引用，删除前校验。 */
    public long countPrescriptionRefs(Integer medicineId) {
        return queryCount("SELECT COUNT(*) FROM prescription_item WHERE medicine_id = ?", medicineId);
    }

    public PageResult<Medicine> page(String keyword, String category, Boolean lowStockOnly,
                                     int pageNo, int pageSize) {
        StringBuilder where = new StringBuilder(" WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        if (keyword != null && !keyword.isEmpty()) {
            where.append(" AND (m.name LIKE ? OR m.code LIKE ?)");
            String like = "%" + keyword + "%";
            params.add(like);
            params.add(like);
        }
        if (category != null && !category.isEmpty()) {
            where.append(" AND m.category = ?");
            params.add(category);
        }
        if (Boolean.TRUE.equals(lowStockOnly)) {
            where.append(" AND m.stock <= m.warn_stock");
        }
        long total = queryCount("SELECT COUNT(*) FROM medicine m" + where, params.toArray());
        int totalPages = total == 0 ? 1 : (int) ((total + pageSize - 1) / pageSize);
        pageNo = Math.min(Math.max(pageNo, 1), totalPages);
        List<Medicine> list = new ArrayList<Medicine>();
        if (total > 0) {
            List<Object> pageParams = new ArrayList<Object>(params);
            pageParams.add((pageNo - 1) * pageSize);
            pageParams.add(pageSize);
            list = queryList(BASE_SELECT + where + " ORDER BY m.stock <= m.warn_stock DESC, m.id "
                    + "LIMIT ?, ?", MAPPER, pageParams.toArray());
        }
        return new PageResult<Medicine>(pageNo, pageSize, total, list);
    }
}
