package com.hospital.util;

import com.hospital.exception.DataAccessException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * 数据库访问入口。
 *
 * <p>职责：
 * <ol>
 *   <li>读取 {@code db.properties}，创建一个 HikariCP 连接池（全局唯一）；</li>
 *   <li>对外只暴露 {@link #getConnection()} 与 {@link #inTransaction}，业务代码不再直接 new DriverManager；</li>
 *   <li>统一关闭资源，避免连接泄漏。</li>
 * </ol>
 *
 * <p>连接池通过 JVM 参数（-Djdbc.url=...）或 classpath 配置文件覆盖，
 * 换一台机器部署时不需要改代码。
 */
public final class DBUtil {

    private static final AppLog LOG = AppLog.of(DBUtil.class);

    private static final Properties CONFIG = loadConfig();

    private static volatile HikariDataSource dataSource;

    private DBUtil() {
    }

    /**
     * 从 classpath 读取默认配置，并按优先级依次覆盖：
     * db.properties（可提交的默认值）→ db.local.properties（本机私密配置，不入库）
     * → 环境变量（部署平台注入）→ JVM 参数（最高优先级）。
     */
    private static Properties loadConfig() {
        Properties props = new Properties();
        loadResource(props, "db.properties");
        loadResource(props, "db.local.properties");
        // 环境变量便于 CI/容器部署，无需把口令写进仓库
        overrideEnv(props, "jdbc.url", "HOSPITAL_DB_URL");
        overrideEnv(props, "jdbc.username", "HOSPITAL_DB_USERNAME");
        overrideEnv(props, "jdbc.password", "HOSPITAL_DB_PASSWORD");
        overrideEnv(props, "upload.dir", "HOSPITAL_UPLOAD_DIR");
        // JVM 参数优先级最高，便于现场临时切换数据库
        override(props, "jdbc.url");
        override(props, "jdbc.username");
        override(props, "jdbc.password");
        override(props, "upload.dir");
        return props;
    }

    private static void loadResource(Properties props, String name) {
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream(name)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            throw new IllegalStateException("读取 " + name + " 失败", e);
        }
    }

    private static void overrideEnv(Properties props, String key, String envName) {
        String value = System.getenv(envName);
        if (value != null && !value.trim().isEmpty()) {
            props.setProperty(key, value.trim());
        }
    }

    private static void override(Properties props, String key) {
        String value = System.getProperty(key);
        if (value != null && !value.trim().isEmpty()) {
            props.setProperty(key, value);
        }
    }

    /** 判断异常链中是否包含数据库唯一键冲突（MySQL 错误码 1062 / SQLState 23000）。 */
    public static boolean isDuplicateKey(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SQLException) {
                SQLException sqlException = (SQLException) current;
                if (sqlException.getErrorCode() == 1062 || "23000".equals(sqlException.getSQLState())) {
                    return true;
                }
            }
            current = current.getCause();
        }
        return false;
    }

    /** 初始化连接池（应用启动时由监听器调用，多次调用是幂等的）。 */
    public static void init() {
        if (dataSource != null) {
            return;
        }
        synchronized (DBUtil.class) {
            if (dataSource != null) {
                return;
            }
            String url = CONFIG.getProperty("jdbc.url");
            HikariConfig config = new HikariConfig();
            config.setPoolName("hospital-pool");
            config.setDriverClassName(CONFIG.getProperty("jdbc.driver", "com.mysql.cj.jdbc.Driver"));
            config.setJdbcUrl(url);
            config.setUsername(CONFIG.getProperty("jdbc.username"));
            config.setPassword(CONFIG.getProperty("jdbc.password"));
            config.setMaximumPoolSize(intOf("jdbc.pool.maximumPoolSize", 15));
            config.setMinimumIdle(intOf("jdbc.pool.minimumIdle", 3));
            config.setConnectionTimeout(longOf("jdbc.pool.connectionTimeout", 10000L));
            config.setIdleTimeout(longOf("jdbc.pool.idleTimeout", 300000L));
            config.setMaxLifetime(longOf("jdbc.pool.maxLifetime", 1200000L));
            config.setConnectionTestQuery("SELECT 1");
            dataSource = new HikariDataSource(config);
            LOG.info("HikariCP 连接池已启动，目标库：" + url);
        }
    }

    private static int intOf(String key, int defaultValue) {
        try {
            return Integer.parseInt(CONFIG.getProperty(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private static long longOf(String key, long defaultValue) {
        try {
            return Long.parseLong(CONFIG.getProperty(key, String.valueOf(defaultValue)).trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public static String getConfig(String key, String defaultValue) {
        return CONFIG.getProperty(key, defaultValue);
    }

    public static int getIntConfig(String key, int defaultValue) {
        return intOf(key, defaultValue);
    }

    /** 从连接池借出一个连接；调用方必须关闭（推荐 try-with-resources）。 */
    public static Connection getConnection() throws SQLException {
        if (dataSource == null) {
            init();
        }
        return dataSource.getConnection();
    }

    /** 事务回调：在同一个连接上完成多张表的写入。 */
    public interface TxCallback<T> {
        T execute(Connection conn) throws Exception;
    }

    /**
     * 在同一个数据库连接上执行一段业务，成功提交、异常回滚。
     *
     * <p>用于开处方（处方主表 + 明细 + 扣库存 + 生成收费单）这类必须
     * 「一起成功或一起失败」的场景，保证不出现半条数据。
     */
    public static <T> T inTransaction(TxCallback<T> callback) {
        Connection conn = null;
        try {
            conn = getConnection();
            conn.setAutoCommit(false);
            T result = callback.execute(conn);
            conn.commit();
            return result;
        } catch (RuntimeException e) {
            rollbackQuietly(conn);
            // 业务异常、越权异常与 DAO 异常必须保留原类型，否则库存不足等
            // 可预期错误会被误包装成 500，且全局异常处理无法给出正确提示。
            throw e;
        } catch (Exception e) {
            rollbackQuietly(conn);
            throw new DataAccessException("事务执行失败：" + e.getMessage(), e);
        } finally {
            resetAutoCommit(conn);
            closeQuietly(conn);
        }
    }

    private static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException e) {
                LOG.error("事务回滚失败", e);
            }
        }
    }

    private static void resetAutoCommit(Connection conn) {
        if (conn != null) {
            try {
                conn.setAutoCommit(true);
            } catch (SQLException e) {
                LOG.error("恢复自动提交失败", e);
            }
        }
    }

    /** 安静关闭任意 AutoCloseable，关闭失败只记日志不打断主流程。 */
    public static void closeQuietly(AutoCloseable... resources) {
        for (AutoCloseable resource : resources) {
            if (resource == null) {
                continue;
            }
            try {
                resource.close();
            } catch (Exception e) {
                LOG.warn("资源关闭失败：" + e.getMessage());
            }
        }
    }

    /** 应用停止时释放连接池。 */
    public static void shutdown() {
        if (dataSource != null) {
            dataSource.close();
            dataSource = null;
            LOG.info("HikariCP 连接池已关闭");
        }
    }

    /** 供监控页/启动自检使用。 */
    public static boolean isReady() {
        return dataSource != null && !dataSource.isClosed();
    }

    /** 当前活跃连接数，用于演示连接池状态。 */
    public static int getActiveConnections() {
        return dataSource == null ? 0 : dataSource.getHikariPoolMXBean().getActiveConnections();
    }

    /** 上传根目录，未配置时使用 ${user.home}/hospital-uploads。 */
    public static String getUploadDir() {
        String dir = CONFIG.getProperty("upload.dir", "").trim();
        if (dir.isEmpty()) {
            dir = System.getProperty("user.home") + "/hospital-uploads";
        }
        return dir;
    }
}
