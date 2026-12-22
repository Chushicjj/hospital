package com.hospital.service;

import com.hospital.dao.PatientDao;
import com.hospital.dao.UserDao;
import com.hospital.dto.RegisterForm;
import com.hospital.entity.Patient;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.util.AppLog;
import com.hospital.util.Constants;
import com.hospital.util.DBUtil;
import com.hospital.util.DateUtil;
import com.hospital.util.LoginSessionRegistry;
import com.hospital.util.PasswordUtil;
import com.hospital.util.Roles;
import com.hospital.util.ValidationUtil;

import java.sql.Connection;
import java.util.Calendar;
import java.util.Date;

/**
 * 认证与账号相关业务：登录、注册、找回密码、修改密码。
 *
 * <p>密码相关逻辑全部收敛在本类：数据库只出现哈希与盐，
 * 任何页面都拿不到明文密码，也无法通过接口反推。
 */
public class AuthService {

    private static final AppLog LOG = AppLog.of(AuthService.class);

    private final UserDao userDao = new UserDao();
    private final PatientDao patientDao = new PatientDao();

    /**
     * 登录校验。
     *
     * <p>安全策略（参照课程设计实例 PPT 的「三次错误锁定」扩展任务）：
     * 同一账号当日连续输错密码达到 {@value com.hospital.util.Constants#MAX_LOGIN_FAIL} 次后，
     * 当天拒绝继续登录，次日自动恢复；登录成功后失败次数清零。
     *
     * @throws BusinessException 用户名或密码错误、当日已锁定、账号被禁用
     */
    public User login(String username, String rawPassword) {
        ValidationUtil.notBlank(username, "用户名");
        ValidationUtil.notBlank(rawPassword, "密码");
        String name = username.trim();
        User user = userDao.findByUsername(name);
        // 用户不存在与密码错误返回同一提示，避免被枚举账号
        if (user == null) {
            LOG.warn("登录失败：账号不存在 " + name);
            throw new BusinessException("用户名或密码错误");
        }
        if (isLockedToday(user)) {
            LOG.warn("登录被拒绝：账号 " + name + " 今日密码连续错误已达 " + Constants.MAX_LOGIN_FAIL + " 次");
            AppLog.audit("LOGIN_FAIL", name, "locked", "当日失败次数已达上限");
            throw new BusinessException("该账号今日密码连续错误 " + Constants.MAX_LOGIN_FAIL
                    + " 次，已锁定至次日 0 点，请明日再试或使用「忘记密码」重置");
        }
        if (!PasswordUtil.verify(rawPassword, user.getSalt(), user.getPasswordHash())) {
            userDao.recordLoginFail(name);
            int failCount = todayFailCount(user) + 1;
            int remaining = Constants.MAX_LOGIN_FAIL - failCount;
            LOG.warn("登录失败：" + name + "，今日第 " + failCount + " 次");
            if (remaining <= 0) {
                AppLog.audit("LOGIN_FAIL", name, "lock", "连续失败 3 次，账号今日锁定");
                throw new BusinessException("密码连续错误 " + Constants.MAX_LOGIN_FAIL
                        + " 次，账号今日已锁定，请明日再试或使用「忘记密码」重置");
            }
            throw new BusinessException("用户名或密码错误，今日还可尝试 " + remaining + " 次");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("该账号已被禁用，请联系管理员");
        }
        // 登录成功：清零当日失败次数，记录最近登录时间
        userDao.resetLoginFail(user.getId());
        userDao.updateLastLogin(user.getId(), new Date());
        user.setFailedCount(0);
        user.setFailedDate(null);
        user.setLastLogin(new Date());
        AppLog.audit("LOGIN", user.getUsername(), "login", "role=" + user.getRole());
        return user;
    }

    /** 当日连续失败次数；不是今天失败过则视为 0（跨天自动重置）。 */
    private int todayFailCount(User user) {
        if (user.getFailedDate() == null || !isSameDay(user.getFailedDate(), new Date())) {
            return 0;
        }
        return user.getFailedCount() == null ? 0 : user.getFailedCount();
    }

    /** 是否处于当日锁定状态。 */
    private boolean isLockedToday(User user) {
        return todayFailCount(user) >= Constants.MAX_LOGIN_FAIL;
    }

    private boolean isSameDay(Date a, Date b) {
        Calendar ca = Calendar.getInstance();
        ca.setTime(a);
        Calendar cb = Calendar.getInstance();
        cb.setTime(b);
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
                && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR);
    }

    /**
     * 患者自助注册：同一事务内创建登录账号与患者档案。
     *
     * <p>两张表必须一起成功，否则会出现「能登录但没有患者档案」的脏数据。
     */
    public User register(RegisterForm form) {
        String username = ValidationUtil.username(form.getUsername());
        String password = ValidationUtil.password(form.getPassword());
        if (!password.equals(form.getConfirmPassword())) {
            throw new BusinessException("两次输入的密码不一致");
        }
        String name = ValidationUtil.length(form.getName(), "姓名", 2, 20);
        String gender = "女".equals(form.getGender()) ? "女" : "男";
        String phone = ValidationUtil.phone(form.getPhone());
        String email = ValidationUtil.optionalEmail(form.getEmail());
        String idCard = ValidationUtil.idCard(form.getIdCard());
        String address = ValidationUtil.optionalLength(form.getAddress(), "联系地址", 200);
        Date birthDate = DateUtil.parseDate(form.getBirthDate());
        if (birthDate == null) {
            throw new BusinessException("请填写出生日期");
        }
        if (birthDate.after(new Date())) {
            throw new BusinessException("出生日期不能晚于今天");
        }
        if (userDao.existsUsername(username, null)) {
            throw new BusinessException("用户名「" + username + "」已被注册，请更换");
        }
        if (patientDao.existsIdCard(idCard, null)) {
            throw new BusinessException("该身份证号已建档，请直接登录或前往门诊服务台处理");
        }

        String salt = PasswordUtil.generateSalt();
        final User user = new User();
        user.setUsername(username);
        user.setSalt(salt);
        user.setPasswordHash(PasswordUtil.hash(password, salt));
        user.setRealName(name);
        user.setRole(Roles.PATIENT);
        user.setPhone(phone);
        user.setEmail(email);
        user.setStatus(1);

        final Patient patient = new Patient();
        patient.setName(name);
        patient.setGender(gender);
        patient.setBirthDate(birthDate);
        patient.setIdCard(idCard);
        patient.setPhone(phone);
        patient.setAddress(address);

        Integer userId = DBUtil.inTransaction(new DBUtil.TxCallback<Integer>() {
            @Override
            public Integer execute(Connection conn) {
                int newUserId = userDao.insert(conn, user);
                patient.setUserId(newUserId);
                patientDao.insert(conn, patient);
                return newUserId;
            }
        });
        user.setId(userId);
        AppLog.audit("REGISTER", username, "register", "patientId=" + patient.getId());
        return user;
    }

    /**
     * 找回密码（模拟短信验证）：校验用户名与预留手机号后重置为随机密码。
     *
     * <p>真实项目会下发短信验证码；此处按课程要求模拟流程，
     * 但校验逻辑与一次性密码策略保持一致。
     *
     * @return 新密码（仅本次展示给用户）
     */
    public String resetPassword(String username, String phone) {
        String name = ValidationUtil.notBlank(username, "用户名");
        String mobile = ValidationUtil.phone(phone);
        User user = userDao.findByUsername(name);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        boolean matched = mobile.equals(user.getPhone());
        if (!matched) {
            Patient patient = patientDao.findByUserId(user.getId());
            matched = patient != null && mobile.equals(patient.getPhone());
        }
        if (!matched) {
            throw new BusinessException("手机号与账号预留信息不一致");
        }
        return issueNewPassword(user, "phone");
    }

    /**
     * 找回密码（邮箱校验）：用户名 + 账号预留邮箱一致后重置为随机密码。
     * 对应课程设计实例 PPT 拓展任务 01「按邮箱或密保问题校验身份，再重置密码」。
     */
    public String resetPasswordByEmail(String username, String email) {
        String name = ValidationUtil.notBlank(username, "用户名");
        String mail = ValidationUtil.email(email);
        User user = userDao.findByUsername(name);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (user.getEmail() == null || user.getEmail().trim().isEmpty()) {
            throw new BusinessException("该账号尚未绑定邮箱，请使用密保问题或手机号找回");
        }
        if (!user.getEmail().trim().equalsIgnoreCase(mail)) {
            throw new BusinessException("邮箱与账号预留信息不一致");
        }
        return issueNewPassword(user, "email");
    }

    /**
     * 找回密码（密保问题校验）：用户名 + 密保答案一致后重置为随机密码。
     * 答案与密码一样以 PBKDF2 加盐哈希存储，库中不保存明文。
     */
    public String resetPasswordByQuestion(String username, String answer) {
        String name = ValidationUtil.notBlank(username, "用户名");
        String input = ValidationUtil.notBlank(answer, "密保答案");
        User user = userDao.findByUsername(name);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!user.isSecuritySet()) {
            throw new BusinessException("该账号尚未设置密保问题，请使用邮箱或手机号找回");
        }
        if (!PasswordUtil.verify(input, user.getSecuritySalt(), user.getSecurityAnswer())) {
            throw new BusinessException("密保答案不正确");
        }
        return issueNewPassword(user, "question");
    }

    /** 校验通过后签发随机新密码，并解除当日登录失败锁定。 */
    private String issueNewPassword(User user, String channel) {
        String newPassword = PasswordUtil.randomPassword(8);
        String salt = PasswordUtil.generateSalt();
        userDao.updatePassword(user.getId(), PasswordUtil.hash(newPassword, salt), salt);
        userDao.resetLoginFail(user.getId());
        // 密码被重置后使该账号原在线会话立即失效
        LoginSessionRegistry.invalidate(user.getId());
        AppLog.audit("PASSWORD", user.getUsername(), "reset", "by=" + channel);
        return newPassword;
    }

    /** 查询账号的密保问题（供找回密码页 Ajax 展示，未设置或账号不存在返回 null）。 */
    public String findSecurityQuestion(String username) {
        if (ValidationUtil.isBlank(username)) {
            return null;
        }
        User user = userDao.findByUsername(username.trim());
        return user != null && user.isSecuritySet() ? user.getSecurityQuestion() : null;
    }

    /** 修改自己的密码：先验证旧密码，再写入新盐与新哈希。 */
    public void changePassword(Integer userId, String oldPassword, String newPassword, String confirmPassword) {
        User user = userDao.findById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        if (!PasswordUtil.verify(oldPassword, user.getSalt(), user.getPasswordHash())) {
            throw new BusinessException("原密码不正确");
        }
        String password = ValidationUtil.password(newPassword);
        if (!password.equals(confirmPassword)) {
            throw new BusinessException("两次输入的新密码不一致");
        }
        if (password.equals(oldPassword)) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        String salt = PasswordUtil.generateSalt();
        userDao.updatePassword(userId, PasswordUtil.hash(password, salt), salt);
        AppLog.audit("PASSWORD", user.getUsername(), "change", "self");
    }

    /** 管理员重置他人密码，返回随机新密码。 */
    public String resetPasswordByAdmin(Integer userId, String operator) {
        User user = userDao.findById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在");
        }
        String newPassword = PasswordUtil.randomPassword(8);
        String salt = PasswordUtil.generateSalt();
        userDao.updatePassword(userId, PasswordUtil.hash(newPassword, salt), salt);
        userDao.resetLoginFail(userId);
        LoginSessionRegistry.invalidate(userId);
        AppLog.audit("PASSWORD", user.getUsername(), "reset", "by=" + operator);
        return newPassword;
    }
}
