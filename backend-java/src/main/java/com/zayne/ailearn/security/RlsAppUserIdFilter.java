package com.zayne.ailearn.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 在所有业务 SQL 执行之前，把 JWT 解析出来的 userId 写入当前 JDBC Connection 的会话参数。
 *
 * <p>目的：配合 V3 migration 开启的 PostgreSQL ROW LEVEL SECURITY（RLS 行级安全），
 * 让当前连接的所有 SELECT/INSERT/UPDATE/DELETE 自动只能碰到 user_id = current_app_user() 的行。
 * 即使应用层代码写漏了 WHERE user_id = ?（越权漏洞），数据库也会物理过滤掉其他用户的行。
 *
 * <p>为什么要用 Filter + ThreadLocal + JdbcTemplate 执行 SET LOCAL：
 *   · HikariCP 是连接池，多个请求复用同一个 Connection。
 *     必须保证「每一次请求处理前设值，请求处理完后立刻清空」，否则会把用户A的 userId
 *     泄漏给下一个复用该 Connection 的用户B（这是连接池+RLS组合最经典的坑）。
 *   · SET LOCAL 的作用域是当前事务。Spring MVC 默认每个请求在 View 渲染后才 commit（OSIV=false 更早），
 *     所以生命周期刚好覆盖整条请求。
 *   · 这里不依赖 Spring 事务管理器，用 JdbcTemplate#execute 直接跑 DCL 语句即可。
 *
 * @see com.zayne.ailearn.config.WebConfig 里 addInterceptors 也注册了这个拦截器
 */
@Component
@Order(1)
public class RlsAppUserIdFilter extends OncePerRequestFilter {

    public static final String APP_USER_ID_SESSION_KEY = "app.current_user_id";

    private final JdbcTemplate jdbcTemplate;

    public RlsAppUserIdFilter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        Long userId = CurrentUserIdHolder.get();   // 来自 UserArgumentResolver 在更早的阶段已经解析 JWT
        try {
            if (userId != null) {
                // 注意这里必须用两个单引号把数字包起来，因为 SET 命令接受的是 TEXT 文本
                // current_app_user() 函数里会自己强转 BIGINT
                jdbcTemplate.execute("SET LOCAL " + APP_USER_ID_SESSION_KEY + " = '" + userId + "'");
            } else {
                // 未登录：把 key 设成空串。current_app_user() 会返回 NULL
                // → 所有 RLS POLICY 的 (user_id = NULL) 都不成立，查表一律 0 行，避免越权
                jdbcTemplate.execute("SET LOCAL " + APP_USER_ID_SESSION_KEY + " = ''");
            }
            filterChain.doFilter(request, response);
        } finally {
            // ⚠️ 非常关键：即使业务抛异常也要重置，否则连接被池复用会串 userId
            try {
                jdbcTemplate.execute("RESET " + APP_USER_ID_SESSION_KEY);
            } catch (Exception ignored) {
                // 重置失败影响下一次请求；此时 HikariCP 连接销毁逻辑会兜底（见 RlsAwareHikariCustomizer）
            }
            CurrentUserIdHolder.clear();
        }
    }
}
