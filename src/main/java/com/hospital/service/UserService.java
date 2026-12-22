package com.hospital.service;

import com.hospital.dao.DoctorDao;
import com.hospital.dao.UserDao;
import com.hospital.entity.User;
import com.hospital.exception.BusinessException;
import com.hospital.util.AppLog;
import com.hospital.util.LoginSessionRegistry;
import com.hospital.util.PageResult;
import com.hospital.util.PasswordUtil;
import com.hospital.util.Roles;
import com.hospital.util.ValidationUtil;

/**
 * 员工账号管理（管理员专用）。
 *
 * <p>业务规则：
 * <ul>
 *   <li>医生账号必须通过「医生管理」创建，保证 sys_user 与 doctor 档案同时存在；</li>
 *   <li>不能删除或禁用自己，不能删除系统中最后一个管理员；</li>
 *   <li>用户名唯一，密码只以哈希形式落库。</li>
 * </ul>
 */
public class UserService {

    private static final AppLog LOG = AppLog.of(UserService.class);

    private final UserDao userDao = new UserDao();
    private final DoctorDao doctorDao = new DoctorDao();

    public PageResult<User> page(String keyword, String role, Integer status, int pageNo, int pageSize) {
        return userDao.page(keyword, role, status, pageNo, pageSize);
    }

    public User get(Integer id) {
        ValidationUtil.requireId(id, "用户");
        User user = userDao.findById(id);
        if (user == null) {
            throw new BusinessException("用户不存在或已被删除");
        }
        return user;
    }

    /**
     * 新增或修改员工账号。
     *
     * @param password 新增时必填；修改时留空表示不改密码
     */
    public void save(User form, String password, User operator) {
        String username = ValidationUtil.username(form.getUsername());
        String realName = ValidationUtil.length(form.getRealName(), "姓名", 2, 20);
        String role = form.getRole();
        if (!Roles.ADMIN.equals(role) && !Roles.NURSE.equals(role)) {
            throw new BusinessException("请通过「医生管理」新增医生账号，通过注册页新增患者账号");
        }
        String phone = ValidationUtil.optionalPhone(form.getPhone());
        String email = ValidationUtil.optionalEmail(form.getEmail());

        if (form.getId() == null) {
            if (ValidationUtil.isBlank(password)) {
                throw new BusinessException("请为账号设置初始密码");
            }
            String pwd = ValidationUtil.password(password);
            if (userDao.existsUsername(username, null)) {
                throw new BusinessException("用户名「" + username + "」已存在");
            }
            String salt = PasswordUtil.generateSalt();
            User user = new User();
            user.setUsername(username);
            user.setSalt(salt);
            user.setPasswordHash(PasswordUtil.hash(pwd, salt));
            user.setRealName(realName);
            user.setRole(role);
            user.setDeptId(form.getDeptId());
            user.setPhone(phone);
            user.setEmail(email);
            user.setStatus(form.getStatus() == null ? 1 : form.getStatus());
            userDao.insert(user);
            AppLog.audit("USER", operator.getUsername(), "create", username + "/" + role);
            return;
        }

        User existing = get(form.getId());
        if (existing.getId().equals(operator.getId()) && !Roles.ADMIN.equals(role)) {
            throw new BusinessException("不能修改自己的管理员角色");
        }
        if (existing.getId().equals(operator.getId())
                && (form.getStatus() == null || form.getStatus() != 1)) {
            throw new BusinessException("不能在编辑账号时禁用自己");
        }
        if (userDao.existsUsername(username, existing.getId())) {
            throw new BusinessException("用户名「" + username + "」已被其他账号使用");
        }
        if (Roles.ADMIN.equals(existing.getRole()) && !Roles.ADMIN.equals(role)
                && countAdmins() <= 1) {
            throw new BusinessException("系统至少保留一名管理员");
        }
        String oldRole = existing.getRole();
        int oldStatus = existing.getStatus() == null ? 1 : existing.getStatus();
        existing.setUsername(username);
        existing.setRealName(realName);
        existing.setRole(role);
        existing.setDeptId(form.getDeptId());
        existing.setPhone(phone);
        existing.setEmail(email);
        existing.setStatus(form.getStatus() == null ? existing.getStatus() : form.getStatus());
        userDao.update(existing);
        boolean passwordChanged = !ValidationUtil.isBlank(password);
        if (passwordChanged) {
            String pwd = ValidationUtil.password(password);
            String salt = PasswordUtil.generateSalt();
            userDao.updatePassword(existing.getId(), PasswordUtil.hash(pwd, salt), salt);
        }
        // 角色变更、被禁用或密码被管理员重置时，立即踢掉该账号已登录会话
        int newStatus = existing.getStatus() == null ? 1 : existing.getStatus();
        if (passwordChanged || newStatus != 1 || !oldRole.equals(existing.getRole())
                || oldStatus != newStatus) {
            LoginSessionRegistry.invalidate(existing.getId());
        }
        AppLog.audit("USER", operator.getUsername(), "update", username + "/" + role);
    }

    /** 用户名是否已被占用（注册/建号时的实时提示）。 */
    public boolean existsUsername(String username) {
        if (ValidationUtil.isBlank(username)) {
            return true;
        }
        return userDao.existsUsername(username.trim(), null);
    }

    /** 个人中心：只允许修改自己的姓名、手机号、邮箱（保留旧签名，不修改密保问题）。 */
    public User updateProfile(User current, String realName, String phone, String email) {
        return updateProfile(current, realName, phone, email, null, null);
    }

    /**
     * 个人中心：修改姓名、手机号、邮箱，并可选设置/修改密保问题与答案。
     *
     * <p>密保答案使用独立随机盐做 PBKDF2 哈希，修改登录密码轮换盐时不会让密保答案失效。
     * 只选问题不填答案且与原问题不同会被拒绝，避免出现“有问题没答案”的半套配置。
     */
    public User updateProfile(User current, String realName, String phone, String email,
                              String question, String answer) {
        User user = get(current.getId());
        user.setRealName(ValidationUtil.length(realName, "姓名", 2, 20));
        user.setPhone(ValidationUtil.optionalPhone(phone));
        user.setEmail(ValidationUtil.optionalEmail(email));

        boolean hasQuestion = !ValidationUtil.isBlank(question);
        boolean hasAnswer = !ValidationUtil.isBlank(answer);
        if (hasAnswer && !hasQuestion) {
            throw new BusinessException("请选择密保问题");
        }
        if (hasQuestion && !hasAnswer) {
            boolean sameAsOld = user.getSecurityQuestion() != null
                    && user.getSecurityQuestion().equals(question.trim());
            if (!sameAsOld) {
                throw new BusinessException("修改密保问题时请同时填写密保答案");
            }
        }
        userDao.update(user);
        if (hasQuestion && hasAnswer) {
            String q = ValidationUtil.length(question, "密保问题", 2, 100);
            String a = ValidationUtil.length(answer, "密保答案", 1, 50);
            String answerSalt = PasswordUtil.generateSalt();
            userDao.updateSecurity(user.getId(), q, PasswordUtil.hash(a, answerSalt), answerSalt);
        }
        AppLog.audit("PROFILE", user.getUsername(), "update", "self");
        return userDao.findById(user.getId());
    }

    public void delete(Integer id, User operator) {
        User user = get(id);
        if (user.getId().equals(operator.getId())) {
            throw new BusinessException("不能删除当前登录的账号");
        }
        if (Roles.ADMIN.equals(user.getRole()) && countAdmins() <= 1) {
            throw new BusinessException("系统至少保留一名管理员，无法删除");
        }
        if (doctorDao.findByUserId(id) != null) {
            throw new BusinessException("该账号关联医生档案，请先在「医生管理」中删除医生");
        }
        userDao.delete(id);
        LoginSessionRegistry.invalidate(id);
        AppLog.audit("USER", operator.getUsername(), "delete", user.getUsername());
    }

    /** 启用/禁用账号，禁用后该账号立即无法登录。 */
    public void toggleStatus(Integer id, User operator) {
        User user = get(id);
        if (user.getId().equals(operator.getId())) {
            throw new BusinessException("不能禁用当前登录的账号");
        }
        int newStatus = (user.getStatus() != null && user.getStatus() == 1) ? 0 : 1;
        if (newStatus == 0 && Roles.ADMIN.equals(user.getRole()) && countAdmins() <= 1) {
            throw new BusinessException("系统至少保留一名可用管理员");
        }
        userDao.updateStatus(id, newStatus);
        if (newStatus == 0) {
            // 禁用账号后立即让原在线会话失效
            LoginSessionRegistry.invalidate(id);
        }
        AppLog.audit("USER", operator.getUsername(), "toggle",
                user.getUsername() + " -> " + (newStatus == 1 ? "启用" : "禁用"));
    }

    public String resetPassword(Integer id, User operator) {
        String newPassword = new AuthService().resetPasswordByAdmin(id, operator.getUsername());
        LOG.info("管理员 " + operator.getUsername() + " 重置了用户 " + id + " 的密码");
        return newPassword;
    }

    private long countAdmins() {
        return userDao.countByRole(Roles.ADMIN, 1);
    }
}
