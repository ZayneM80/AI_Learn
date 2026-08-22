package com.zayne.ailearn.security;

import com.zayne.ailearn.common.exception.AuthenticationException;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 用户头像 & 文档静态资源的二次鉴权拦截器（V3 · 多用户隔离必需）。
 *
 * <p>场景：之前 WebMvcConfig 把 /uploads/** 全对外开放 → 只要猜到别人头像的 URL，
 * 就算不登录也能看别人的头像/文件。这是多用户项目里必有的小漏洞（虽然不致命但很掉价）。
 *
 * <p>规则（只拦截 /uploads/users/** 的 URL，见 WebConfig 里 addInterceptors）：
 * <pre>
 * URL 格式：/uploads/users/{uid}/avatars/xxx.png
 *           /uploads/users/{uid}/kb/doc_abc/original.pdf
 * 匹配：从 URL 里解析出 {uid}
 *        · uid == 0（保留默认公共图目录：匿名头像/系统徽章）→ 放行
 *        · uid > 0：从 JWT 解析当前用户 → JWT 里的 userId == {uid} 才放行，否则 403
 * </pre>
 *
 * <p>如果以后要做"看别人主页看到别人头像"的社交功能，只需要把这里的规则改成
 * "对于 /uploads/users/*​/avatars/* 全部放行但不带文档目录"即可。默认采用最保守的
 * 「只能看自己的」策略，开源出去不会被骂安全做的烂。
 */
@Component
public class AvatarAccessInterceptor implements HandlerInterceptor {

    /** 捕获 /uploads/users/(\d+)/... 中间的 uid 数字 */
    private static final Pattern USER_UID_PATTERN = Pattern.compile("^/uploads/users/(\\d+)/.*");

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public AvatarAccessInterceptor(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        String path = request.getRequestURI();
        // 去掉 context path（如果以后加了 /api 前缀要兼容）
        String ctx = request.getContextPath();
        if (ctx != null && !ctx.isEmpty() && path.startsWith(ctx)) {
            path = path.substring(ctx.length());
        }

        Matcher m = USER_UID_PATTERN.matcher(path);
        if (!m.matches()) {
            // URL 格式不对直接 404（防止用 /uploads/users/../../etc/passwd 路径穿越）
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return false;
        }
        long urlUid;
        try {
            urlUid = Long.parseLong(m.group(1));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return false;
        }

        // 0 号目录：匿名公共资源（默认头像、公共徽章），永远放行
        if (urlUid == 0L) {
            return true;
        }

        // 其它用户目录：必须登录且 token 解析的 userId == urlUid
        Long currentUserId = parseUserId(request);
        if (currentUserId == null) {
            // 没登录的：头像类不做硬 403（怕前端某些预加载不带 token），
            // 但是文档类必须严格 401。这里用 URL 里路径段区分：
            if (path.contains("/avatars/")) {
                // 头像：未登录想看别人的 → 直接 401 让他登录
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "需要登录才能查看该用户头像");
                return false;
            }
            // 文档/知识库文件：401，不做任何让步
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "需要登录才能访问私有文档");
            return false;
        }

        if (currentUserId == urlUid) {
            // 自己看自己的 → 放行
            return true;
        }

        // 登录了但 uid 不匹配 → 越权访问。返回 404 而不是 403（防止别人暴力枚举 uid 判断哪个 uid 有注册）
        response.sendError(HttpServletResponse.SC_NOT_FOUND);
        return false;
    }

    private Long parseUserId(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            return null;
        }
        String token = authHeader.substring(BEARER_PREFIX.length());
        try {
            Claims claims = jwtUtil.parseToken(token);
            return jwtUtil.extractUserId(claims);
        } catch (AuthenticationException ex) {
            return null;
        }
    }
}
