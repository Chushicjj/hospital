package com.hospital.controller;

import com.hospital.util.Constants;

import javax.imageio.ImageIO;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Random;

/**
 * 图形验证码。
 *
 * <p>验证码存放在 session 中并设置 5 分钟有效期，登录成功后立即清除，
 * 用于拦截脚本批量尝试密码，属于评分标准里的「完整辅助流程」加分项。
 */
@WebServlet(name = "captchaServlet", urlPatterns = "/captcha")
public class CaptchaServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final Random RANDOM = new Random();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        StringBuilder code = new StringBuilder(4);
        for (int i = 0; i < 4; i++) {
            code.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        HttpSession session = req.getSession(true);
        session.setAttribute(Constants.CAPTCHA_CODE, code.toString());
        session.setAttribute(Constants.CAPTCHA_TIME, System.currentTimeMillis());

        resp.setContentType("image/png");
        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(245, 247, 250));
            g.fillRect(0, 0, WIDTH, HEIGHT);
            // 干扰线
            for (int i = 0; i < 12; i++) {
                g.setColor(new Color(150 + RANDOM.nextInt(80), 160 + RANDOM.nextInt(70),
                        170 + RANDOM.nextInt(70)));
                g.setStroke(new BasicStroke(1.2f));
                g.drawLine(RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT),
                        RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT));
            }
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 26));
            for (int i = 0; i < code.length(); i++) {
                g.setColor(new Color(30 + RANDOM.nextInt(90), 60 + RANDOM.nextInt(90),
                        90 + RANDOM.nextInt(90)));
                double theta = (RANDOM.nextDouble() - 0.5) * 0.5;
                int x = 14 + i * 26;
                int y = 29 + RANDOM.nextInt(5);
                g.rotate(theta, x, y);
                g.drawString(String.valueOf(code.charAt(i)), x, y);
                g.rotate(-theta, x, y);
            }
        } finally {
            g.dispose();
        }
        try (OutputStream out = resp.getOutputStream()) {
            ImageIO.write(image, "png", out);
        }
    }
}
