package com.health.consultation.common.redis;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Redis 缓存工具类：基于 StringRedisTemplate + Jackson（避免默认泛型反序列化问题）。
 * 提供 JSON 读写、TTL 控制，以及基于 Lua 原子脚本的固定窗口限流。
 * Redis 不可用时：读返回 null（走 DB 兜底）、限流放行（fail-open），保证可用性。
 */
@Slf4j
@Component
public class RedisCacheUtil {

    /** 固定窗口计数限流：INCR + 首访 EXPIRE，超限返回 0 */
    private static final String LUA_RATE_LIMIT = """
            local current = redis.call('INCR', KEYS[1])
            if current == 1 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            if current > tonumber(ARGV[2]) then
                return 0
            end
            return 1
            """;

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final RedisScript<Long> rateLimitScript;

    public RedisCacheUtil(StringRedisTemplate stringRedisTemplate, ObjectMapper objectMapper) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
        this.rateLimitScript = new DefaultRedisScript<>(LUA_RATE_LIMIT, Long.class);
    }

    // ------------------------------------------------------------------
    // 基础读写
    // ------------------------------------------------------------------

    public void set(String key, Object value, Duration ttl) {
        try {
            stringRedisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception e) {
            log.warn("[Redis] 写入失败 key={}: {}", key, e.getMessage());
        }
    }

    public void setString(String key, String value, Duration ttl) {
        try {
            stringRedisTemplate.opsForValue().set(key, value, ttl);
        } catch (Exception e) {
            log.warn("[Redis] 写入失败 key={}: {}", key, e.getMessage());
        }
    }

    public <T> T get(String key, Class<T> type) {
        try {
            String json = stringRedisTemplate.opsForValue().get(key);
            if (json == null) {
                return null;
            }
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            log.warn("[Redis] 读取失败 key={}: {}", key, e.getMessage());
            return null;
        }
    }

    public String getString(String key) {
        try {
            return stringRedisTemplate.opsForValue().get(key);
        } catch (Exception e) {
            log.warn("[Redis] 读取失败 key={}: {}", key, e.getMessage());
            return null;
        }
    }

    public boolean hasKey(String key) {
        try {
            return Boolean.TRUE.equals(stringRedisTemplate.hasKey(key));
        } catch (Exception e) {
            return false;
        }
    }

    public void delete(String... keys) {
        try {
            stringRedisTemplate.delete(List.of(keys));
        } catch (Exception e) {
            log.warn("[Redis] 删除失败: {}", e.getMessage());
        }
    }

    public void expire(String key, Duration ttl) {
        try {
            stringRedisTemplate.expire(key, ttl.toMillis(), TimeUnit.MILLISECONDS);
        } catch (Exception e) {
            log.warn("[Redis] 设置过期失败 key={}: {}", key, e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // 限流（Lua 原子操作）
    // ------------------------------------------------------------------

    /**
     * 固定窗口限流：窗口 windowSeconds 内最多 limit 次。
     *
     * @return true 放行；false 拒绝（请求过于频繁）
     */
    public boolean tryAcquire(String key, long limit, long windowSeconds) {
        try {
            Long result = stringRedisTemplate.execute(
                    rateLimitScript,
                    List.of(key),
                    String.valueOf(windowSeconds),
                    String.valueOf(limit));
            // Redis 不可用时 result 为 null → 放行（fail-open）
            return result == null || result == 1L;
        } catch (Exception e) {
            log.error("[RateLimit] Redis 异常，放行 key={}: {}", key, e.getMessage());
            return true;
        }
    }
}
