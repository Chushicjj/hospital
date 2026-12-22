package com.hospital.util;

import com.hospital.exception.BusinessException;

import javax.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 文件上传工具：校验类型与大小、重命名后落盘。
 *
 * <p>安全要点：
 * <ol>
 *   <li>只允许白名单扩展名，显式拒绝 jsp/php/exe 等可执行后缀；</li>
 *   <li>限制单个文件大小（默认 5MB），由 db.properties 配置；</li>
 *   <li>磁盘文件名使用 UUID 重命名，原始文件名只存数据库，杜绝路径穿越；</li>
 *   <li>文件存放在 webapp 之外的目录，无法被直接 URL 访问，只能走鉴权后的下载接口。</li>
 * </ol>
 */
public final class FileUploadUtil {

    /** 明确的危险后缀，即使配置里误加入也一律拒绝。 */
    private static final Set<String> DANGEROUS = new LinkedHashSet<String>(Arrays.asList(
            "jsp", "jspx", "php", "asp", "aspx", "exe", "dll", "sh", "bat", "cmd", "js", "html", "htm"));

    private FileUploadUtil() {
    }

    /** 上传结果。 */
    public static class StoredFile {
        private final String originalName;
        private final String storedName;
        private final String relativePath;
        private final long size;
        private final String contentType;

        public StoredFile(String originalName, String storedName, String relativePath, long size, String contentType) {
            this.originalName = originalName;
            this.storedName = storedName;
            this.relativePath = relativePath;
            this.size = size;
            this.contentType = contentType;
        }

        public String getOriginalName() {
            return originalName;
        }

        public String getStoredName() {
            return storedName;
        }

        public String getRelativePath() {
            return relativePath;
        }

        public long getSize() {
            return size;
        }

        public String getContentType() {
            return contentType;
        }
    }

    public static Set<String> allowedExtensions() {
        String raw = DBUtil.getConfig("upload.allowedExtensions", "jpg,jpeg,png,gif,pdf,doc,docx");
        Set<String> set = new LinkedHashSet<String>();
        for (String item : raw.split(",")) {
            String ext = item.trim().toLowerCase(Locale.ROOT);
            if (!ext.isEmpty() && !DANGEROUS.contains(ext)) {
                set.add(ext);
            }
        }
        return set;
    }

    public static int maxSizeMb() {
        return DBUtil.getIntConfig("upload.maxSizeMb", 5);
    }

    /**
     * 保存上传文件。
     *
     * @param part   表单文件项
     * @param subDir 业务子目录，如 patient / record
     * @return 未选择文件时返回 null
     */
    public static StoredFile save(Part part, String subDir) throws IOException {
        if (part == null || part.getSize() <= 0) {
            return null;
        }
        long maxBytes = maxSizeMb() * 1024L * 1024L;
        if (part.getSize() > maxBytes) {
            throw new BusinessException("文件大小不能超过 " + maxSizeMb() + "MB");
        }

        String originalName = sanitizeFileName(part.getSubmittedFileName());
        if (originalName.isEmpty()) {
            throw new BusinessException("无法识别上传文件名");
        }
        String ext = extensionOf(originalName);
        if (ext.isEmpty() || !allowedExtensions().contains(ext)) {
            throw new BusinessException("不支持的文件类型：" + (ext.isEmpty() ? "未知" : ext)
                    + "，仅允许 " + String.join("/", allowedExtensions()));
        }
        if (DANGEROUS.contains(ext)) {
            throw new BusinessException("禁止上传可执行脚本文件");
        }

        String monthDir = new SimpleDateFormat("yyyyMM").format(new Date());
        Path targetDir = resolveDir(subDir + "/" + monthDir);
        Files.createDirectories(targetDir);

        String storedName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path targetFile = targetDir.resolve(storedName).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new BusinessException("非法的文件存储路径");
        }

        try (InputStream in = part.getInputStream()) {
            Files.copy(in, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }
        String relativePath = subDir + "/" + monthDir + "/" + storedName;
        AppLog.audit("UPLOAD", "system", "save", originalName + " -> " + relativePath);
        return new StoredFile(originalName, storedName, relativePath, part.getSize(), part.getContentType());
    }

    /** 把相对路径解析为上传根目录下的真实文件，并阻断 ../ 穿越。 */
    public static File resolve(String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty()) {
            throw new BusinessException("文件路径为空");
        }
        Path root = new File(DBUtil.getUploadDir()).getAbsoluteFile().toPath().normalize();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException("非法的文件路径");
        }
        File file = target.toFile();
        if (!file.exists() || !file.isFile()) {
            throw new BusinessException("文件不存在或已被删除");
        }
        return file;
    }

    public static void deleteQuietly(String relativePath) {
        try {
            if (relativePath != null && !relativePath.isEmpty()) {
                resolve(relativePath).delete();
            }
        } catch (Exception e) {
            AppLog.of(FileUploadUtil.class).warn("删除文件失败：" + relativePath + "，" + e.getMessage());
        }
    }

    private static Path resolveDir(String relativeDir) {
        Path root = new File(DBUtil.getUploadDir()).getAbsoluteFile().toPath().normalize();
        Path dir = root.resolve(relativeDir).normalize();
        if (!dir.startsWith(root)) {
            throw new BusinessException("非法的目录路径");
        }
        return dir;
    }

    /** 去掉浏览器可能带上的路径部分，只保留文件名。 */
    private static String sanitizeFileName(String submitted) {
        if (submitted == null) {
            return "";
        }
        String name = submitted.replace('\\', '/');
        int idx = name.lastIndexOf('/');
        if (idx >= 0) {
            name = name.substring(idx + 1);
        }
        return name.replaceAll("[\\r\\n\\t]", "").trim();
    }

    private static String extensionOf(String fileName) {
        int idx = fileName.lastIndexOf('.');
        return idx < 0 ? "" : fileName.substring(idx + 1).toLowerCase(Locale.ROOT);
    }
}
