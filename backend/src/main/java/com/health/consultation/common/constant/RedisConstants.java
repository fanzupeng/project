package com.health.consultation.common.constant;

import java.time.Duration;

/**
 * Redis Key 常量与缓存过期时间
 */
public final class RedisConstants {

    private RedisConstants() {
    }

    /** 限流前缀 */
    public static final String RATE_LIMIT_PREFIX = "rl:";

    /** WebSocket 连接信息前缀（hash：userId/connectedAt/lastActiveAt） */
    public static final String WS_SESSION_PREFIX = "ws:session:";

    /** 缓存名称：科室启用列表 */
    public static final String CACHE_DEPT_ENABLED = "dept:enabled";

    /** 缓存名称：症状启用列表 */
    public static final String CACHE_SYMPTOM_ENABLED = "symptom:enabled";

    /** 缓存名称：问诊会话 */
    public static final String CACHE_SESSION = "session";

    /** 字典缓存 TTL（24h，静态数据） */
    public static final Duration DICT_TTL = Duration.ofHours(24);

    /** 会话缓存 TTL（10min，状态频繁变更，配合写失效） */
    public static final Duration SESSION_TTL = Duration.ofMinutes(10);
}
