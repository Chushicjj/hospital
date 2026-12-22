package com.hospital.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 收费单号生成器：B + 时间戳 + 4 位随机数。
 *
 * <p>数据库对 bill_no 建了唯一索引，即使极端情况下重复也会被拦下，
 * 不会出现两张单号相同的收费单。
 */
public final class BillNoUtil {

    private BillNoUtil() {
    }

    public static String next() {
        String time = new SimpleDateFormat("yyyyMMddHHmmss").format(new Date());
        int random = ThreadLocalRandom.current().nextInt(1000, 10000);
        return "B" + time + random;
    }
}
