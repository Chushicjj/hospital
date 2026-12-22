package com.hospital.dao;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统计查询：供首页图表使用。
 *
 * <p>只放「需要分组聚合」的查询；单值统计直接复用各模块 DAO 的 count 方法，
 * 避免同一个数字在两处写两遍 SQL。
 */
public class StatsDao extends BaseDao {

    private static final RowMapper<Map<String, Object>> CHART_MAPPER = new RowMapper<Map<String, Object>>() {
        @Override
        public Map<String, Object> map(ResultSet rs) throws SQLException {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("label", rs.getString("label"));
            item.put("value", rs.getInt("value"));
            return item;
        }
    };

    private static final RowMapper<Map<String, Object>> DEPT_MAPPER = new RowMapper<Map<String, Object>>() {
        @Override
        public Map<String, Object> map(ResultSet rs) throws SQLException {
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("id", rs.getInt("id"));
            item.put("label", rs.getString("label"));
            item.put("value", rs.getInt("value"));
            return item;
        }
    };

    /** 近 7 天每天的挂号数量（缺失日期在 Service 中补 0）。 */
    public List<Map<String, Object>> weeklyAppointments() {
        return queryList("SELECT DATE_FORMAT(appoint_date, '%m-%d') AS label, COUNT(*) AS value "
                + "FROM appointment WHERE appoint_date >= DATE_SUB(CURDATE(), INTERVAL 6 DAY) "
                + "GROUP BY appoint_date ORDER BY appoint_date", CHART_MAPPER);
    }

    /** 本月各科室挂号量，用于科室分布图。 */
    public List<Map<String, Object>> deptAppointments() {
        return queryList("SELECT d.id AS id, d.name AS label, COUNT(*) AS value "
                + "FROM appointment a JOIN doctor doc ON a.doctor_id = doc.id "
                + "JOIN department d ON doc.dept_id = d.id "
                + "WHERE a.appoint_date >= DATE_FORMAT(CURDATE(), '%Y-%m-01') "
                + "GROUP BY d.id, d.name ORDER BY value DESC, d.id", DEPT_MAPPER);
    }

    /** 补齐缺失日期，保证折线图 X 轴连续。 */
    public List<Map<String, Object>> weeklyAppointmentsFilled() {
        List<Map<String, Object>> raw = weeklyAppointments();
        Map<String, Integer> lookup = new LinkedHashMap<String, Integer>();
        for (Map<String, Object> item : raw) {
            lookup.put(String.valueOf(item.get("label")), ((Number) item.get("value")).intValue());
        }
        List<Map<String, Object>> result = new ArrayList<Map<String, Object>>();
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("MM-dd");
        for (int i = 6; i >= 0; i--) {
            java.util.Date day = com.hospital.util.DateUtil.plusDays(new java.util.Date(), -i);
            String label = sdf.format(day);
            Map<String, Object> item = new LinkedHashMap<String, Object>();
            item.put("label", label);
            item.put("date", com.hospital.util.DateUtil.formatDate(day));
            Integer value = lookup.get(label);
            item.put("value", value == null ? 0 : value);
            result.add(item);
        }
        return result;
    }
}
