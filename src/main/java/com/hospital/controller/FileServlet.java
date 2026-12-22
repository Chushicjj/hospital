package com.hospital.controller;

import com.hospital.entity.Attachment;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.service.AttachmentService;
import com.hospital.service.PatientService;
import com.hospital.util.FileUploadUtil;
import com.hospital.util.WebUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;

/**
 * 受控的文件读取入口。
 *
 * <p>文件本体存放在 webapp 目录之外，浏览器无法直接按 URL 拿到，
 * 所有读取都要经过这里的归属校验：
 * <ul>
 *   <li>/files/download?id=附件编号 —— 病历附件等，鉴权后以附件形式下载；</li>
 *   <li>/files/avatar?patientId=患者编号 —— 患者头像，仅在允许范围内内联显示。</li>
 * </ul>
 */
@WebServlet(name = "fileServlet", urlPatterns = {"/files/download", "/files/avatar"})
public class FileServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    private final AttachmentService attachmentService = new AttachmentService();
    private final PatientService patientService = new PatientService();

    @Override
    protected void handle(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        User user = currentUser(req);
        if ("/files/avatar".equals(servletPath(req))) {
            serveAvatar(req, resp, user);
        } else {
            downloadAttachment(req, resp, user);
        }
    }

    private void downloadAttachment(HttpServletRequest req, HttpServletResponse resp, User user)
            throws Exception {
        Integer id = WebUtil.integerParam(req, "id");
        if (id == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少附件编号");
            return;
        }
        Attachment attachment = attachmentService.get(id);
        File file = attachmentService.resolveForDownload(id, user);

        resp.setContentType("application/octet-stream");
        resp.setHeader("Content-Disposition", "attachment; filename=\""
                + URLEncoder.encode(attachment.getOriginalName(), "UTF-8").replace("+", "%20") + "\"");
        resp.setContentLengthLong(file.length());
        resp.setHeader("X-Content-Type-Options", "nosniff");
        try (InputStream in = new FileInputStream(file); OutputStream out = resp.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
        }
    }

    private void serveAvatar(HttpServletRequest req, HttpServletResponse resp, User user) throws Exception {
        Integer patientId = WebUtil.integerParam(req, "patientId");
        if (patientId == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少患者编号");
            return;
        }
        Patient patient = patientService.getScoped(patientId, user);
        if (patient.getAvatar() == null || patient.getAvatar().isEmpty()) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "该患者未上传头像");
            return;
        }
        File file = FileUploadUtil.resolve(patient.getAvatar());
        resp.setContentType(contentTypeOf(patient.getAvatar()));
        resp.setContentLengthLong(file.length());
        resp.setHeader("Cache-Control", "private, max-age=300");
        resp.setHeader("X-Content-Type-Options", "nosniff");
        try (InputStream in = new FileInputStream(file); OutputStream out = resp.getOutputStream()) {
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
            }
            out.flush();
        }
    }

    private String contentTypeOf(String path) {
        String lower = path.toLowerCase();
        if (lower.endsWith(".png")) {
            return "image/png";
        }
        if (lower.endsWith(".gif")) {
            return "image/gif";
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        return "image/jpeg";
    }
}
