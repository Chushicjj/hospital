package com.hospital.dao;

import com.hospital.entity.Attachment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * 附件元数据访问。文件本体在磁盘，数据库只存索引信息。
 */
public class AttachmentDao extends BaseDao {

    private static final String BASE_SELECT =
            "SELECT a.id, a.biz_type, a.biz_id, a.original_name, a.stored_name, a.file_path, "
                    + "a.file_size, a.content_type, a.uploader_id, a.create_time, u.real_name AS uploader_name "
                    + "FROM attachment a LEFT JOIN sys_user u ON a.uploader_id = u.id ";

    private static final RowMapper<Attachment> MAPPER = new RowMapper<Attachment>() {
        @Override
        public Attachment map(ResultSet rs) throws SQLException {
            Attachment attachment = new Attachment();
            attachment.setId(rs.getInt("id"));
            attachment.setBizType(rs.getString("biz_type"));
            attachment.setBizId(rs.getInt("biz_id"));
            attachment.setOriginalName(rs.getString("original_name"));
            attachment.setStoredName(rs.getString("stored_name"));
            attachment.setFilePath(rs.getString("file_path"));
            attachment.setFileSize(rs.getLong("file_size"));
            attachment.setContentType(rs.getString("content_type"));
            int uploaderId = rs.getInt("uploader_id");
            attachment.setUploaderId(rs.wasNull() ? null : uploaderId);
            attachment.setCreateTime(rs.getTimestamp("create_time"));
            attachment.setUploaderName(rs.getString("uploader_name"));
            return attachment;
        }
    };

    public int insert(Attachment attachment) {
        return insert("INSERT INTO attachment (biz_type, biz_id, original_name, stored_name, file_path, "
                        + "file_size, content_type, uploader_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                attachment.getBizType(), attachment.getBizId(), attachment.getOriginalName(),
                attachment.getStoredName(), attachment.getFilePath(), attachment.getFileSize(),
                attachment.getContentType(), attachment.getUploaderId());
    }

    public Attachment findById(Integer id) {
        return queryOne(BASE_SELECT + "WHERE a.id = ?", MAPPER, id);
    }

    public List<Attachment> listByBiz(String bizType, Integer bizId) {
        return queryList(BASE_SELECT + "WHERE a.biz_type = ? AND a.biz_id = ? ORDER BY a.id DESC",
                MAPPER, bizType, bizId);
    }

    public int delete(Integer id) {
        return update("DELETE FROM attachment WHERE id = ?", id);
    }
}
