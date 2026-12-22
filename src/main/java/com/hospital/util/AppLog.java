package com.hospital.util;

import java.io.File;
import java.util.Date;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

/**
 * 统一日志门面（基于 JDK 自带 java.util.logging，无需额外依赖）。
 *
 * <p>日志同时输出到控制台和 {@code ${user.home}/hospital-logs/app.log}，
 * 关键操作（登录、增删改、异常）全部留痕，便于验收时查证。
 */
public final class AppLog {

    private static final String LOGGER_NAME = "com.hospital";
    private static final Logger ROOT = Logger.getLogger(LOGGER_NAME);
    private static volatile boolean initialized = false;

    private final Logger logger;

    private AppLog(Logger logger) {
        this.logger = logger;
    }

    public static AppLog of(Class<?> clazz) {
        ensureInitialized();
        return new AppLog(Logger.getLogger(LOGGER_NAME + "." + clazz.getSimpleName()));
    }

    private static synchronized void ensureInitialized() {
        if (initialized) {
            return;
        }
        ROOT.setUseParentHandlers(false);
        ROOT.setLevel(Level.INFO);
        Formatter formatter = new PlainFormatter();

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.INFO);
        console.setFormatter(formatter);
        ROOT.addHandler(console);

        try {
            File dir = new File(System.getProperty("user.home"), "hospital-logs");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IllegalStateException("无法创建日志目录: " + dir);
            }
            // 5MB 滚动，保留 5 个历史文件
            FileHandler fileHandler = new FileHandler(new File(dir, "app.log").getAbsolutePath(),
                    5 * 1024 * 1024, 5, true);
            fileHandler.setEncoding("UTF-8");
            fileHandler.setLevel(Level.INFO);
            fileHandler.setFormatter(formatter);
            ROOT.addHandler(fileHandler);
        } catch (Exception e) {
            ROOT.warning("文件日志初始化失败，仅输出到控制台：" + e.getMessage());
        }
        initialized = true;
    }

    public void info(String message) {
        logger.log(Level.INFO, message);
    }

    public void warn(String message) {
        logger.log(Level.WARNING, message);
    }

    public void error(String message, Throwable t) {
        logger.log(Level.SEVERE, message, t);
    }

    public void error(String message) {
        logger.log(Level.SEVERE, message);
    }

    /** 访问日志/业务审计统一格式：类型 | 用户 | 动作 | 详情 */
    public static void audit(String type, String user, String action, String detail) {
        ensureInitialized();
        Logger.getLogger(LOGGER_NAME + ".audit")
                .info(String.format("[%s] user=%s action=%s detail=%s", type, user, action, detail));
    }

    private static final class PlainFormatter extends Formatter {
        @Override
        public String format(LogRecord record) {
            StringBuilder sb = new StringBuilder();
            sb.append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS").format(new Date(record.getMillis())))
                    .append(" [").append(record.getLevel().getName()).append("] ")
                    .append(shortName(record.getLoggerName()))
                    .append(" - ").append(formatMessage(record)).append(System.lineSeparator());
            if (record.getThrown() != null) {
                java.io.StringWriter sw = new java.io.StringWriter();
                record.getThrown().printStackTrace(new java.io.PrintWriter(sw));
                sb.append(sw);
            }
            return sb.toString();
        }

        private String shortName(String loggerName) {
            if (loggerName == null) {
                return "app";
            }
            int idx = loggerName.lastIndexOf('.');
            return idx >= 0 ? loggerName.substring(idx + 1) : loggerName;
        }
    }
}
