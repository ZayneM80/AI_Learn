package com.zayne.ailearn.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 可选鉴权：方法参数标注后，未登录返回 null 不抛异常。
 * 保证游客也能用核心出题/答题流程。
 *
 * <p>用法：{@code public void api(@OptionalUser Long userId)}
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface OptionalUser {
}
