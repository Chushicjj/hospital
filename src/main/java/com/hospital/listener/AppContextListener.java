package com.hospital.listener;

import com.hospital.util.AppLog;
import com.hospital.util.DBUtil;
import com.hospital.util.LoginSessionRegistry;
import com.hospital.util.OnlineCounter;

import javax.servlet.ServletContext;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.http.HttpSessionEvent;
import javax.servlet.http.HttpSessionListener;
import java.util.Date;

/**
 * 应用生命周期监听器。
 *
 * <p>启动时初始化连接池并写入应用版本信息，停止时释放连接池；
 * 同时监听 session 创建与销毁，维护在线人数。
 */
public class AppContextListener implements ServletContextListener, HttpSessionListener {

    private static final AppLog LOG = AppLog.of(AppContextListener.class);

    @Override
    public void contextInitialized(ServletContextEvent event) {
        // 服务器无图形界面，验证码绘制需要显式开启 headless
        System.setProperty("java.awt.headless", "true");
        ServletContext context = event.getServletContext();
        context.setAttribute("appName", "仁和医院信息管理系统");
        context.setAttribute("appVersion", "1.1.1");
        context.setAttribute("startTime", new Date());
        try {
            DBUtil.init();
            LOG.info("应用启动完成，上传目录：" + DBUtil.getUploadDir());
        } catch (RuntimeException e) {
            LOG.error("应用启动失败：连接池初始化异常，请检查数据库是否可用", e);
            context.setAttribute("dbInitError", e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        DBUtil.shutdown();
        LOG.info("应用已停止，连接池资源已释放");
    }

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        OnlineCounter.increase();
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        OnlineCounter.decrease();
        // 会话超时或被回收时，同步释放「单账号单会话」登记，避免账号被僵尸会话占住
        LoginSessionRegistry.unregister(se.getSession());
    }
}
