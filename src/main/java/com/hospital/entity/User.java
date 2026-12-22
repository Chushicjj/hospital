package com.hospital.entity;

import com.hospital.util.Roles;

import java.io.Serializable;
import java.util.Date;

/**
 * 系统用户：管理员、医生、护士、患者共用一张登录表，通过 role 区分权限。
 */
public class User implements Serializable {

    private static final long serialVersionUID = 1L;

    private Integer id;
    private String username;
    /** PBKDF2 哈希值，绝不输出到页面 */
    private String passwordHash;
    private String salt;
    private String realName;
    private String role;
    private Integer deptId;
    /** 关联查询字段：科室名称 */
    private String deptName;
    private String phone;
    private String email;
    private String avatar;
    private Integer status;
    private Date lastLogin;
    private Date createTime;
    /** 当日连续登录失败次数（达到阈值当日锁定，参照课程设计实例 PPT 的「三次错误锁定」） */
    private Integer failedCount;
    /** 最近一次登录失败日期 */
    private Date failedDate;
    /** 密保问题（找回密码方式之一） */
    private String securityQuestion;
    /** 密保答案哈希，绝不输出到页面 */
    private String securityAnswer;
    /** 密保答案独立盐，修改登录密码不会影响它 */
    private String securitySalt;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Integer getDeptId() {
        return deptId;
    }

    public void setDeptId(Integer deptId) {
        this.deptId = deptId;
    }

    public String getDeptName() {
        return deptName;
    }

    public void setDeptName(String deptName) {
        this.deptName = deptName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Date getLastLogin() {
        return lastLogin;
    }

    public void setLastLogin(Date lastLogin) {
        this.lastLogin = lastLogin;
    }

    public Date getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Date createTime) {
        this.createTime = createTime;
    }

    public Integer getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(Integer failedCount) {
        this.failedCount = failedCount;
    }

    public Date getFailedDate() {
        return failedDate;
    }

    public void setFailedDate(Date failedDate) {
        this.failedDate = failedDate;
    }

    public String getSecurityQuestion() {
        return securityQuestion;
    }

    public void setSecurityQuestion(String securityQuestion) {
        this.securityQuestion = securityQuestion;
    }

    public String getSecurityAnswer() {
        return securityAnswer;
    }

    public void setSecurityAnswer(String securityAnswer) {
        this.securityAnswer = securityAnswer;
    }

    public String getSecuritySalt() {
        return securitySalt;
    }

    public void setSecuritySalt(String securitySalt) {
        this.securitySalt = securitySalt;
    }

    /** 是否已设置密保问题（至少设置了问题与答案哈希）。 */
    public boolean isSecuritySet() {
        return securityQuestion != null && !securityQuestion.trim().isEmpty()
                && securityAnswer != null && !securityAnswer.isEmpty()
                && securitySalt != null && !securitySalt.isEmpty();
    }

    /** 供 JSP 判断：EL 中写 ${loginUser.admin} */
    public boolean isAdmin() {
        return Roles.ADMIN.equals(role);
    }

    public boolean isDoctor() {
        return Roles.DOCTOR.equals(role);
    }

    public boolean isPatient() {
        return Roles.PATIENT.equals(role);
    }

    public boolean isStaff() {
        return Roles.isStaff(role);
    }

    public String getRoleName() {
        return Roles.displayName(role);
    }

    public String getStatusText() {
        return status != null && status == 1 ? "正常" : "已禁用";
    }
}
