package com.hospital.util;

import com.hospital.exception.BusinessException;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * 日期工具：统一页面提交的 {@code yyyy-MM-dd} 字符串与 {@link Date} 之间的转换。
 *
 * <p>SimpleDateFormat 非线程安全，因此每次调用都新建实例；
 * 解析失败时抛出业务异常，由控制器转成表单提示而不是 500 错误。
 */
public final class DateUtil {

    public static final String DATE_PATTERN = "yyyy-MM-dd";
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    private DateUtil() {
    }

    /** 解析日期，空白返回 null。 */
    public static Date parseDate(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return parse(text.trim(), DATE_PATTERN, "日期格式应为 yyyy-MM-dd");
    }

    /** 解析日期时间，空白返回 null。 */
    public static Date parseDateTime(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        return parse(text.trim(), DATETIME_PATTERN, "时间格式应为 yyyy-MM-dd HH:mm:ss");
    }

    private static Date parse(String text, String pattern, String message) {
        SimpleDateFormat sdf = new SimpleDateFormat(pattern);
        sdf.setLenient(false);
        try {
            return sdf.parse(text);
        } catch (ParseException e) {
            throw new BusinessException(message + "，当前值：" + text);
        }
    }

    public static String format(Date date, String pattern) {
        return date == null ? "" : new SimpleDateFormat(pattern).format(date);
    }

    public static String formatDate(Date date) {
        return format(date, DATE_PATTERN);
    }

    public static java.sql.Date toSqlDate(Date date) {
        return date == null ? null : new java.sql.Date(date.getTime());
    }

    public static java.sql.Timestamp toSqlTimestamp(Date date) {
        return date == null ? null : new java.sql.Timestamp(date.getTime());
    }

    public static Date today() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTime();
    }

    public static Date plusDays(Date date, int days) {
        Calendar c = Calendar.getInstance();
        c.setTime(date);
        c.add(Calendar.DAY_OF_MONTH, days);
        return c.getTime();
    }

    /** 计算周岁，用于患者年龄展示。 */
    public static int ageOf(Date birthDate) {
        if (birthDate == null) {
            return 0;
        }
        Calendar birth = Calendar.getInstance();
        birth.setTime(birthDate);
        Calendar now = Calendar.getInstance();
        int age = now.get(Calendar.YEAR) - birth.get(Calendar.YEAR);
        if (now.get(Calendar.DAY_OF_YEAR) < birth.get(Calendar.DAY_OF_YEAR)) {
            age--;
        }
        return Math.max(age, 0);
    }

    /** 两个日期相差天数（end - start）。 */
    public static long daysBetween(Date start, Date end) {
        if (start == null || end == null) {
            return 0;
        }
        long diff = end.getTime() - start.getTime();
        return Math.max(diff / (24 * 60 * 60 * 1000L), 0);
    }
}
