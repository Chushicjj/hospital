package com.hospital.util;

/**
 * 全局常量：会话键、分页、状态码等集中定义，避免魔法值散落各文件。
 */
public final class Constants {

    /** 登录用户在 session 中的键名 */
    public static final String SESSION_USER = "loginUser";
    /** 一次性提示消息 */
    public static final String FLASH_SUCCESS = "flashSuccess";
    public static final String FLASH_ERROR = "flashError";
    /** 表单回显数据 */
    public static final String FORM_DATA = "formData";

    /** 默认及最大分页大小 */
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 100;

    /** 验证码在 session 中的键名 */
    public static final String CAPTCHA_CODE = "captchaCode";
    public static final String CAPTCHA_TIME = "captchaTime";
    /** 验证码有效期（毫秒） */
    public static final long CAPTCHA_TTL = 5 * 60 * 1000L;

    /** 当日连续登录失败达到该次数后锁定当日登录（参照课程设计实例 PPT「三次错误锁定」） */
    public static final int MAX_LOGIN_FAIL = 3;

    /** 「记住用户名」Cookie 名称与有效期（7 天） */
    public static final String REMEMBER_USERNAME_COOKIE = "remember_username";
    public static final int REMEMBER_USERNAME_MAX_AGE = 7 * 24 * 60 * 60;

    /** 通用启用/停用状态 */
    public static final int STATUS_ENABLED = 1;
    public static final int STATUS_DISABLED = 0;

    /** 挂号状态 */
    public static final String APPT_BOOKED = "BOOKED";
    public static final String APPT_VISITED = "VISITED";
    public static final String APPT_CANCELLED = "CANCELLED";

    /** 处方状态 */
    public static final String PRES_ISSUED = "ISSUED";
    public static final String PRES_DISPENSED = "DISPENSED";
    public static final String PRES_REFUNDED = "REFUNDED";

    /** 住院状态 */
    public static final String ADM_IN_HOSPITAL = "IN_HOSPITAL";
    public static final String ADM_DISCHARGED = "DISCHARGED";

    /** 收费单状态 */
    public static final String BILL_UNPAID = "UNPAID";
    public static final String BILL_PAID = "PAID";
    public static final String BILL_REFUNDED = "REFUNDED";
    /** 未缴费即取消业务时作废，区别于已缴费后的退费。 */
    public static final String BILL_CANCELLED = "CANCELLED";

    /** 收费业务类型 */
    public static final String BIZ_REG = "REG";
    public static final String BIZ_PRESCRIPTION = "PRESCRIPTION";
    public static final String BIZ_ADMISSION = "ADMISSION";

    /** 附件业务类型 */
    public static final String ATT_PATIENT = "PATIENT";
    public static final String ATT_RECORD = "RECORD";

    /** 就诊时段 */
    public static final String[] TIME_SLOTS = {"上午", "下午"};

    private Constants() {
    }
}
