package com.hospital.util;

import com.hospital.exception.BusinessException;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * 服务端校验工具：表单校验一律在 Service 层再执行一次。
 *
 * <p>前端 required / pattern 只是体验优化，可以被绕过；
 * 真正决定数据能否入库的是这里的校验。
 */
public final class ValidationUtil {

    private static final Pattern USERNAME = Pattern.compile("^[a-zA-Z0-9_]{4,20}$");
    private static final Pattern PHONE = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern ID_CARD = Pattern.compile("^\\d{17}[\\dXx]$");
    private static final Pattern PASSWORD = Pattern.compile("^.{6,32}$");
    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    private ValidationUtil() {
    }

    public static String notBlank(String value, String label) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessException(label + "不能为空");
        }
        return value.trim();
    }

    public static String length(String value, String label, int min, int max) {
        String v = notBlank(value, label);
        if (v.length() < min || v.length() > max) {
            throw new BusinessException(label + "长度应为 " + min + "~" + max + " 个字符");
        }
        return v;
    }

    public static String optionalLength(String value, String label, int max) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String v = value.trim();
        if (v.length() > max) {
            throw new BusinessException(label + "长度不能超过 " + max + " 个字符");
        }
        return v;
    }

    public static String username(String value) {
        String v = notBlank(value, "用户名");
        if (!USERNAME.matcher(v).matches()) {
            throw new BusinessException("用户名需为 4~20 位字母、数字或下划线");
        }
        return v;
    }

    public static String password(String value) {
        String v = notBlank(value, "密码");
        if (!PASSWORD.matcher(v).matches()) {
            throw new BusinessException("密码长度应为 6~32 位");
        }
        return v;
    }

    public static String phone(String value) {
        String v = notBlank(value, "手机号");
        if (!PHONE.matcher(v).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
        return v;
    }

    public static String optionalPhone(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return phone(value);
    }

    /** 邮箱校验（必填场景，找回密码用）。 */
    public static String email(String value) {
        String v = notBlank(value, "邮箱");
        if (v.length() > 100 || !EMAIL.matcher(v).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        return v;
    }

    /** 可空邮箱：为空返回 null，非空则校验格式。 */
    public static String optionalEmail(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return email(value);
    }

    /**
     * 身份证校验：18 位 + 校验位算法，避免录入明显错误的数据。
     */
    public static String idCard(String value) {
        String v = notBlank(value, "身份证号").toUpperCase();
        if (!ID_CARD.matcher(v).matches()) {
            throw new BusinessException("身份证号应为 18 位");
        }
        int[] weight = {7, 9, 10, 5, 8, 4, 2, 1, 6, 3, 7, 9, 10, 5, 8, 4, 2};
        char[] check = {'1', '0', 'X', '9', '8', '7', '6', '5', '4', '3', '2'};
        int sum = 0;
        for (int i = 0; i < 17; i++) {
            sum += (v.charAt(i) - '0') * weight[i];
        }
        if (check[sum % 11] != v.charAt(17)) {
            throw new BusinessException("身份证号校验位不正确，请核对");
        }
        return v;
    }

    public static int positiveInt(String value, String label) {
        int v = intValue(value, label);
        if (v <= 0) {
            throw new BusinessException(label + "必须大于 0");
        }
        return v;
    }

    public static int nonNegativeInt(String value, String label) {
        int v = intValue(value, label);
        if (v < 0) {
            throw new BusinessException(label + "不能为负数");
        }
        return v;
    }

    public static int intValue(String value, String label) {
        String v = notBlank(value, label);
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            throw new BusinessException(label + "必须是整数");
        }
    }

    public static BigDecimal money(String value, String label) {
        String v = notBlank(value, label);
        try {
            BigDecimal amount = new BigDecimal(v).setScale(2, BigDecimal.ROUND_HALF_UP);
            if (amount.compareTo(BigDecimal.ZERO) < 0) {
                throw new BusinessException(label + "不能为负数");
            }
            return amount;
        } catch (NumberFormatException e) {
            throw new BusinessException(label + "必须是数字");
        }
    }

    public static Integer requireId(Integer id, String label) {
        if (id == null || id <= 0) {
            throw new BusinessException(label + "参数缺失或非法");
        }
        return id;
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
