package com.zayne.ailearn.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 必选鉴权：方法参数标注后，未登录或凭证无效直接抛 AuthenticationException（401）。
 *
 * <p>用法：{@code public void api(@CurrentUser Long userId)}
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUser {
}
