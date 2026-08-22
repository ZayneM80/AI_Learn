package com.zayne.ailearn.config;

import com.zayne.ailearn.security.RlsAppUserIdFilter;
import com.zayne.ailearn.security.UserArgumentResolver;
import com.zayne.ailearn.security.AvatarAccessInterceptor;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Web 配置（V3 · 多用户安全版本）：
 * <ul>
 *   <li>CORS：允许跨域</li>
 *   <li>注册 {@link UserArgumentResolver} 解析 @CurrentUser / @OptionalUser，同时写入 ThreadLocal 供 RLS 读取</li>
 *   <li>静态资源：/uploads/users/** 映射到本地 ./data/users/（按用户分桶），并加 {@link AvatarAccessInterceptor} 鉴权
 *       ——禁止 A 用户直接通过 URL 看 B 用户的头像 / 文档</li>
 *   <li>注册 {@link RlsAppUserIdFilter}：在每次请求的 SQL 之前，往 PostgreSQL Connection 写 SET LOCAL app.current_user_id='xxx'，
 *       RLS 策略生效后，所有 SQL 物理上只能碰到自己用户的数据行（终极兜底）。</li>
 * </ul>
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final UserArgumentResolver userArgumentResolver;
    private final AvatarAccessInterceptor avatarAccessInterceptor;

    public WebConfig(UserArgumentResolver userArgumentResolver,
                     AvatarAccessInterceptor avatarAccessInterceptor) {
        this.userArgumentResolver = userArgumentResolver;
        this.avatarAccessInterceptor = avatarAccessInterceptor;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true)
                .maxAge(3600);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(userArgumentResolver);
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 头像访问鉴权：/uploads/users/{uid}/avatars/*，只有自己的 uid 匹配时允许访问
        registry.addInterceptor(avatarAccessInterceptor)
                .addPathPatterns("/uploads/users/**")
                .order(0);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // /uploads/users/** → ./data/users/（按用户分桶：{uid}/avatars, {uid}/kb/{docId}）
        registry.addResourceHandler("/uploads/users/**")
                .addResourceLocations("file:./data/users/")
                .setCachePeriod(60 * 60 * 24); // 1 天浏览器缓存（头像基本不变）

        // 兼容旧 URL：/uploads/avatars/* → 仍能访问老用户的头像（V3 升级后新头像都写进 users/{uid}/avatars 了，
        // 这里保留 1 个版本兼容，1.1 后可以删掉）
        registry.addResourceHandler("/uploads/avatars/**")
                .addResourceLocations("file:./data/uploads/avatars/")
                .setCachePeriod(60 * 60 * 24);
    }

    /**
     * RLS Filter：必须在所有业务 Filter 之前执行，并且保证只注册一次。
     * Spring Boot 会自动扫描 @Component 注册一次 Filter；这里再用 FilterRegistrationBean 显式指定顺序、
     * 防止多个 Filter 执行顺序不稳定导致的 userId 设置晚于 SQL 执行。
     */
    @Bean
    public FilterRegistrationBean<RlsAppUserIdFilter> rlsFilterRegistration(RlsAppUserIdFilter filter) {
        FilterRegistrationBean<RlsAppUserIdFilter> reg = new FilterRegistrationBean<>(filter);
        reg.setOrder(Integer.MIN_VALUE + 100);   // 越早越好：必须在 JpaTransactionManager / OpenEntityManagerInViewInterceptor 拿到连接之前
        reg.addUrlPatterns("/*");
        reg.setName("rlsAppUserIdFilter");
        return reg;
    }
}
