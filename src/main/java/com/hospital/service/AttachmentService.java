package com.hospital.service;

import com.hospital.dao.AttachmentDao;
import com.hospital.dao.DoctorDao;
import com.hospital.dao.MedicalRecordDao;
import com.hospital.dao.PatientDao;
import com.hospital.entity.Attachment;
import com.hospital.entity.Doctor;
import com.hospital.entity.MedicalRecord;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.exception.ForbiddenException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.FileUploadUtil;

import javax.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 附件业务：上传落盘 + 鉴权下载。
 *
 * <p>文件保存在 webapp 之外的目录，浏览器无法直接访问 URL 拿到文件，
 * 必须经过本类的归属校验后由 Servlet 流式输出。
 */
public class AttachmentService {

    private final AttachmentDao attachmentDao = new AttachmentDao();
    private final PatientDao patientDao = new PatientDao();
    private final MedicalRecordDao recordDao = new MedicalRecordDao();
    private final DoctorDao doctorDao = new DoctorDao();

    public Attachment store(Part part, String bizType, Integer bizId, User uploader) throws IOException {
        if (!Constants.ATT_PATIENT.equals(bizType) && !Constants.ATT_RECORD.equals(bizType)) {
            throw new BusinessException("不支持的附件业务类型");
        }
        FileUploadUtil.StoredFile stored = FileUploadUtil.save(part, bizType.toLowerCase());
        if (stored == null) {
            return null;
        }
        Attachment attachment = new Attachment();
        attachment.setBizType(bizType);
        attachment.setBizId(bizId);
        attachment.setOriginalName(stored.getOriginalName());
        attachment.setStoredName(stored.getStoredName());
        attachment.setFilePath(stored.getRelativePath());
        attachment.setFileSize(stored.getSize());
        attachment.setContentType(stored.getContentType());
        attachment.setUploaderId(uploader == null ? null : uploader.getId());
        int id = attachmentDao.insert(attachment);
        attachment.setId(id);
        AppLog.audit("UPLOAD", uploader == null ? "system" : uploader.getUsername(), "attach",
                stored.getOriginalName() + " -> " + stored.getRelativePath());
        return attachment;
    }

    public List<Attachment> listByRecord(Integer recordId) {
        return attachmentDao.listByBiz(Constants.ATT_RECORD, recordId);
    }

    /**
     * 下载前鉴权：患者只能下载自己病历的附件，医生可下载本科室范围内的病历附件。
     */
    public File resolveForDownload(Integer attachmentId, User user) {
        Attachment attachment = attachmentDao.findById(attachmentId);
        if (attachment == null) {
            throw new BusinessException("附件不存在");
        }
        if (user.isPatient()) {
            Patient self = patientDao.findByUserId(user.getId());
            if (self == null) {
                throw new ForbiddenException("未找到患者档案");
            }
            if (Constants.ATT_RECORD.equals(attachment.getBizType())) {
                MedicalRecord record = recordDao.findById(attachment.getBizId());
                if (record == null || !self.getId().equals(record.getPatientId())) {
                    throw new ForbiddenException("无权下载他人的病历附件");
                }
            } else if (Constants.ATT_PATIENT.equals(attachment.getBizType())
                    && !self.getId().equals(attachment.getBizId())) {
                throw new ForbiddenException("无权下载他人的附件");
            }
        } else if (user.isDoctor()) {
            if (!Constants.ATT_RECORD.equals(attachment.getBizType())) {
                throw new ForbiddenException("无权下载该附件");
            }
            MedicalRecord record = recordDao.findById(attachment.getBizId());
            Doctor viewer = doctorDao.findByUserId(user.getId());
            Doctor writer = record == null ? null : doctorDao.findById(record.getDoctorId());
            if (viewer == null || writer == null || !viewer.getDeptId().equals(writer.getDeptId())) {
                throw new ForbiddenException("只能下载本科室病历的附件");
            }
        }
        return FileUploadUtil.resolve(attachment.getFilePath());
    }

    public Attachment get(Integer id) {
        Attachment attachment = attachmentDao.findById(id);
        if (attachment == null) {
            throw new BusinessException("附件不存在");
        }
        return attachment;
    }
}
