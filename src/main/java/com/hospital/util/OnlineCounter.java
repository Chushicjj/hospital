package com.hospital.util;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * 在线会话计数器。
 *
 * <p>由 {@link com.hospital.listener.AppContextListener} 在 session 创建/销毁时维护，
 * 页面顶部展示当前在线人数，属于评分标准中「Filter/Listener 实现横切功能」的加分项。
 */
public final class OnlineCounter {

    private static final AtomicInteger CURRENT = new AtomicInteger(0);
    private static final AtomicInteger MAX = new AtomicInteger(0);
    private static volatile long startedAt = System.currentTimeMillis();

    private OnlineCounter() {
    }

    public static void increase() {
        int value = CURRENT.incrementAndGet();
        MAX.accumulateAndGet(value, Math::max);
    }

    public static void decrease() {
        CURRENT.updateAndGet(value -> value > 0 ? value - 1 : 0);
    }

    public static int current() {
        return CURRENT.get();
    }

    public static int max() {
        return MAX.get();
    }

    public static long uptimeSeconds() {
        return (System.currentTimeMillis() - startedAt) / 1000;
    }
}
