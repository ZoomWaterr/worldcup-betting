package com.ldy.common.context;

public class UserContext {

    private static final ThreadLocal<Long> USER_THREAD_LOCAL = new ThreadLocal<>();

    public static void set(Long userId) {
        USER_THREAD_LOCAL.set(userId);
    }

    public static Long get() {
        return USER_THREAD_LOCAL.get();
    }

    public static void remove() {
        USER_THREAD_LOCAL.remove();
    }
}
