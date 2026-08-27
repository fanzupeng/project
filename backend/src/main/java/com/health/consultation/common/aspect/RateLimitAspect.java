package com.health.consultation.common.aspect;

import com.health.consultation.common.annotation.RateLimit;
import com.health.consultation.common.constant.RedisConstants;
import com.health.consultation.common.exception.BusinessException;
import com.health.consultation.common.redis.RedisCacheUtil;
import com.health.consultation.common.ResultCode;
import com.health.consultation.common.utils.UserContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 限流切面：对被 {@link RateLimit} 注解的方法做 Redis 固定窗口限流。
 * 超限抛出 {@link ResultCode#RATE_LIMITED}（HTTP 429）。
 */
@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    private final RedisCacheUtil redisCacheUtil;

    @Around(value = "@annotation(rateLimit)", argNames = "pjp,rateLimit")
    public Object around(ProceedingJoinPoint pjp, RateLimit rateLimit) throws Throwable {
        String identity = resolveIdentity(rateLimit.byUser());
        String keyName = rateLimit.key().isBlank() ? pjp.getSignature().getName() : rateLimit.key();
        String key = RedisConstants.RATE_LIMIT_PREFIX + keyName + ":" + identity;

        boolean allowed = redisCacheUtil.tryAcquire(key, rateLimit.limit(), rateLimit.windowSeconds());
        if (!allowed) {
            log.warn("[RateLimit] 触发限流 key={} limit={}/{}s", key, rateLimit.limit(), rateLimit.windowSeconds());
            throw new BusinessException(ResultCode.RATE_LIMITED);
        }
        return pjp.proceed();
    }

    private String resolveIdentity(boolean byUser) {
        if (byUser) {
            Long userId = UserContext.getUserId();
            if (userId != null) {
                return "u" + userId;
            }
        }
        return "ip:" + clientIp();
    }

    private String clientIp() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "unknown";
        }
        return attrs.getRequest().getRemoteAddr();
    }
}
