package com.hospital.util;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 角色定义与展示名。
 *
 * <p>采用集中常量而非散落的字符串比较，新增角色只需改这一处；
 * 页面用 {@code ${roleNames[user.role]}} 显示中文名称。
 */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String DOCTOR = "DOCTOR";
    public static final String NURSE = "NURSE";
    public static final String PATIENT = "PATIENT";

    private static final Map<String, String> NAMES = new LinkedHashMap<String, String>();

    static {
        NAMES.put(ADMIN, "系统管理员");
        NAMES.put(DOCTOR, "医生");
        NAMES.put(NURSE, "护士");
        NAMES.put(PATIENT, "患者");
    }

    private Roles() {
    }

    /** 供 JSP 下拉框与列表展示使用。 */
    public static Map<String, String> names() {
        return NAMES;
    }

    public static String displayName(String role) {
        String name = NAMES.get(role);
        return name == null ? "未知角色" : name;
    }

    /** 是否为医院内部员工（非患者）。 */
    public static boolean isStaff(String role) {
        return ADMIN.equals(role) || DOCTOR.equals(role) || NURSE.equals(role);
    }

    public static boolean isValid(String role) {
        return NAMES.containsKey(role);
    }
}
