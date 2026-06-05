package com.zhixueban.socrates.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 登录校验标记注解。
 *
 * <p>本轮仅提供认证骨架，默认只对显式标记的接口生效。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Documented
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireLogin {
}
