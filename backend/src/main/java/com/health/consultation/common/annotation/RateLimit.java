package com.health.consultation.common.annotation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流注解（配合 {@code RateLimitAspect}）。
 * 基于 Redis 固定窗口计数，按用户 / IP 维度限流。
 * <pre>
 * &#64;RateLimit(key = "chat", limit = 20, windowSeconds = 60)
 * </pre>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /** 限流 key 前缀（为空时使用方法名） */
    String key() default "";

    /** 窗口内最大请求次数 */
    int limit() default 10;

    /** 时间窗口（秒） */
    int windowSeconds() default 60;

    /** true 按登录用户限流；false 按 IP 限流 */
    boolean byUser() default true;
}
