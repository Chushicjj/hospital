package com.hospital.dao;

import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 行映射器：把 ResultSet 的当前行转换为实体对象。
 *
 * <p>与 BaseDao 配合，避免在每个查询里重复写 while(rs.next()) 与取值代码。
 *
 * @param <T> 实体类型
 */
public interface RowMapper<T> {

    T map(ResultSet rs) throws SQLException;
}
