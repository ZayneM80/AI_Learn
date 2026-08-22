package com.zayne.ailearn.security;

import com.zayne.ailearn.common.exception.AuthenticationException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;

/**
 * 参数解析器：统一处理 {@link CurrentUser}（必选）与 {@link OptionalUser}（可选）注解。
 *
 * <p>从 {@code Authorization: Bearer <jwt>} 提取 userId 注入到 Controller 方法参数。
 */
@Component
public class UserArgumentResolver implements HandlerMethodArgumentResolver {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public UserArgumentResolver(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return parameter.getParameterType() == Long.class
                && (parameter.hasParameterAnnotation(CurrentUser.class)
                || parameter.hasParameterAnnotation(OptionalUser.class));
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {
        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            return handleMissing(parameter);
        }
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return handleMissing(parameter);
        }
        String token = authHeader.substring(BEARER_PREFIX.length());
        try {
            Claims claims = jwtUtil.parseToken(token);
            Long userId = jwtUtil.extractUserId(claims);
            // ★ 多用户 RLS：先把 userId 放进 ThreadLocal，给 RlsAppUserIdFilter 往 PostgreSQL 连接写 SET LOCAL
            //   （保证 Controller 参数解析完成前，RLS 已经生效，避免 ArgumentResolver 内部查 DB 时 POLICY 没开）
            CurrentUserIdHolder.set(userId);
            return userId;
        } catch (AuthenticationException ex) {
            return handleMissing(parameter);
        }
    }

    /** 可选登录返回 null；必选登录抛 401 */
    private Long handleMissing(MethodParameter parameter) {
        if (parameter.hasParameterAnnotation(OptionalUser.class)) {
            return null;
        }
        throw new AuthenticationException();
    }

    /** 辅助：便于其他地方复用解析逻辑 */
    public static boolean isBearer(String authHeader) {
        return authHeader != null && authHeader.startsWith(BEARER_PREFIX);
    }

    /** 辅助：提取 token */
    public static List<String> empty() {
        return List.of();
    }
}
