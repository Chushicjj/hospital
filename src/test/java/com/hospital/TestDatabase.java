package com.hospital;

import org.junit.Assume;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * 集成测试数据库工具。
 *
 * <p>使用独立的 {@code hospital_db_test} 数据库，每个测试前根据
 * {@code sql/hospital_db.sql} 重建表结构与演示数据，绝不触碰开发库 hospital_db。
 * 连接参数可用环境变量 HOSPITAL_TEST_DB_HOST/PORT/USERNAME/PASSWORD/NAME 覆盖，
 * 便于 CI 的 MySQL 服务容器接入。
 */
public final class TestDatabase {

    private static final String HOST = env("HOSPITAL_TEST_DB_HOST", "127.0.0.1");
    private static final String PORT = env("HOSPITAL_TEST_DB_PORT", "3306");
    private static final String USER = env("HOSPITAL_TEST_DB_USERNAME", "root");
    private static final String PASSWORD = env("HOSPITAL_TEST_DB_PASSWORD", "123456");
    private static final String DB_NAME = env("HOSPITAL_TEST_DB_NAME", "hospital_db_test");
    private static final String PARAMS = "?useUnicode=true&characterEncoding=utf8&useSSL=false"
            + "&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&allowMultiQueries=true";

    private static String schemaBody;

    static {
        configureSystemProperties();
    }

    private TestDatabase() {
    }

    /** 在 DBUtil 首次加载前，把连接参数指向独立测试库。 */
    public static void configureSystemProperties() {
        System.setProperty("jdbc.url", jdbcUrl());
        System.setProperty("jdbc.username", USER);
        System.setProperty("jdbc.password", PASSWORD);
    }

    public static String jdbcUrl() {
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + DB_NAME + PARAMS;
    }

    private static String serverUrl() {
        return "jdbc:mysql://" + HOST + ":" + PORT + "/" + PARAMS;
    }

    private static String env(String key, String defaultValue) {
        String value = System.getenv(key);
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    /**
     * 重建测试库。MySQL 不可用时：CI 环境直接失败；本地默认跳过集成测试。
     */
    public static void reset() {
        try {
            rebuild();
        } catch (Exception e) {
            if ("true".equalsIgnoreCase(System.getenv("CI"))) {
                throw new IllegalStateException("CI 环境无法连接 MySQL 测试库：" + e.getMessage(), e);
            }
            Assume.assumeNoException("MySQL 测试库不可用，跳过集成测试：" + e.getMessage(), e);
        }
    }

    private static void rebuild() throws Exception {
        Class.forName("com.mysql.cj.jdbc.Driver");
        try (Connection conn = DriverManager.getConnection(serverUrl(), USER, PASSWORD);
             Statement st = conn.createStatement()) {
            st.execute("CREATE DATABASE IF NOT EXISTS `" + DB_NAME + "` "
                    + "DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci");
        }
        try (Connection conn = DriverManager.getConnection(jdbcUrl(), USER, PASSWORD);
             Statement st = conn.createStatement()) {
            st.execute("SET FOREIGN_KEY_CHECKS=0");
            List<String> tables = new ArrayList<String>();
            try (ResultSet rs = st.executeQuery("SHOW TABLES")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            for (String table : tables) {
                st.execute("DROP TABLE IF EXISTS `" + table + "`");
            }
            st.execute("SET FOREIGN_KEY_CHECKS=1");
            executeScript(st, schemaBody());
        }
    }

    private static void executeScript(Statement st, String sql) throws SQLException {
        boolean hasResult = st.execute(sql);
        while (hasResult || st.getUpdateCount() != -1) {
            hasResult = st.getMoreResults();
        }
    }

    private static String schemaBody() throws Exception {
        if (schemaBody == null) {
            String full = new String(Files.readAllBytes(Paths.get("sql", "hospital_db.sql")),
                    StandardCharsets.UTF_8);
            String marker = "USE hospital_db;";
            int idx = full.indexOf(marker);
            String body = idx >= 0 ? full.substring(idx + marker.length()) : full;
            schemaBody = body.replace("hospital_db", DB_NAME);
        }
        return schemaBody;
    }

    /** 查询单个数值，便于集成测试直接断言数据库状态。 */
    public static long queryLong(String sql, Object... params) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(), USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("测试查询失败：" + sql, e);
        }
    }

    /** 查询单个字符串。 */
    public static String queryString(String sql, Object... params) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(), USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("测试查询失败：" + sql, e);
        }
    }

    /** 执行一条写入 SQL，用于准备特殊测试数据或验证数据库约束。 */
    public static int execute(String sql, Object... params) {
        try (Connection conn = DriverManager.getConnection(jdbcUrl(), USER, PASSWORD);
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("测试写入失败：" + sql, e);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        if (params == null) {
            return;
        }
        for (int i = 0; i < params.length; i++) {
            Object value = params[i];
            if (value == null) {
                ps.setNull(i + 1, Types.NULL);
            } else if (value instanceof Integer) {
                ps.setInt(i + 1, (Integer) value);
            } else if (value instanceof Long) {
                ps.setLong(i + 1, (Long) value);
            } else {
                ps.setObject(i + 1, value);
            }
        }
    }
}
