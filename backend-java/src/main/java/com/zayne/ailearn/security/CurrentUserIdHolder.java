package com.zayne.ailearn.security;

/**
 * RLS 用的 userId ThreadLocal 中转。
 *
 * <p>为什么需要这个中转：
 *   · UserArgumentResolver 在 Controller 方法调用前已经通过 JWT 解析出了 userId
 *   · RlsAppUserIdFilter 是一个 Servlet Filter，在 ArgumentResolver 之前执行，
 *     这时拿不到 userId，得先放到 ThreadLocal 里等 Filter 的 doFilter 后续跑完 RESET 的时候一起清理。
 *   · 本项目选择的链路是：JwtAuthFilter 解析 JWT → 放到 ThreadLocal → UserArgumentResolver 从这里拿 →
 *     RlsAppUserIdFilter 也从这里 SET LOCAL 到 PostgreSQL。
 */
public final class CurrentUserIdHolder {

    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();

    private CurrentUserIdHolder() {}

    public static void set(Long userId) {
        USER_ID.set(userId);
    }

    public static Long get() {
        return USER_ID.get();
    }

    public static void clear() {
        USER_ID.remove();
    }
}
