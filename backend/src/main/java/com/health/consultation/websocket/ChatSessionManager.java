package com.health.consultation.websocket;

import com.health.consultation.common.constant.RedisConstants;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocket 会话管理器：userId → sessionId → 连接集合（支持单用户多会话隔离）
 * - 内存 Map 负责实时消息路由（单实例）
 * - Redis hash 记录连接信息（ws:session:{sessionId} → userId/connectedAt/lastActiveAt），
 *   便于多实例横向扩展时查看/统计在线会话
 * - 心跳扫描：关闭超过 {@code websocket.heartbeat-timeout-seconds} 未活动的连接
 */
@Component
public class ChatSessionManager {

    private static final CloseStatus HEARTBEAT_TIMEOUT = new CloseStatus(4401, "心跳超时");

    private final StringRedisTemplate stringRedisTemplate;
    private final long heartbeatTimeoutMillis;
    private final Map<Long, Map<Long, Set<WebSocketSession>>> sessions = new ConcurrentHashMap<>();

    public ChatSessionManager(StringRedisTemplate stringRedisTemplate,
                              @Value("${websocket.heartbeat-timeout-seconds:60}") long heartbeatTimeoutSeconds) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.heartbeatTimeoutMillis = heartbeatTimeoutSeconds * 1000L;
    }

    public void add(Long userId, Long sessionId, WebSocketSession session) {
        sessions.computeIfAbsent(userId, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(sessionId, k -> new CopyOnWriteArraySet<>())
                .add(session);
        // Redis 记录连接信息（幂等，多端共用一个会话时覆盖写即可）
        try {
            String key = RedisConstants.WS_SESSION_PREFIX + sessionId;
            stringRedisTemplate.opsForHash().put(key, "userId", String.valueOf(userId));
            stringRedisTemplate.opsForHash().put(key, "connectedAt", String.valueOf(System.currentTimeMillis()));
        } catch (Exception ignored) {
            // Redis 不可用不影响连接建立
        }
    }

    public void remove(Long userId, Long sessionId, WebSocketSession session) {
        Map<Long, Set<WebSocketSession>> userSessions = sessions.get(userId);
        if (userSessions == null) {
            return;
        }
        Set<WebSocketSession> set = userSessions.get(sessionId);
        boolean empty = false;
        if (set != null) {
            set.remove(session);
            empty = set.isEmpty();
            if (empty) {
                userSessions.remove(sessionId);
            }
        }
        if (userSessions.isEmpty()) {
            sessions.remove(userId);
        }
        // 该会话无存活连接时清除 Redis 记录
        if (empty) {
            try {
                stringRedisTemplate.delete(RedisConstants.WS_SESSION_PREFIX + sessionId);
            } catch (Exception ignored) {
                // Redis 不可用忽略
            }
        }
    }

    /** 向指定用户 / 指定会话的所有连接推送（多端同时接收） */
    public void sendToUserSession(Long userId, Long sessionId, String payload) {
        Map<Long, Set<WebSocketSession>> userSessions = sessions.get(userId);
        if (userSessions == null) {
            return;
        }
        Set<WebSocketSession> set = userSessions.get(sessionId);
        if (set == null) {
            return;
        }
        for (WebSocketSession session : set) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(new TextMessage(payload));
                }
            } catch (IOException ignored) {
                // 发送失败忽略，close 时统一清理
            }
        }
    }

    public int onlineCount() {
        return sessions.values().stream()
                .flatMap(m -> m.values().stream())
                .mapToInt(Set::size)
                .sum();
    }

    /** 心跳扫描：关闭长时间无消息的连接，并刷新存活连接的 Redis lastActiveAt */
    public void scanAndCloseIdle() {
        long now = System.currentTimeMillis();
        sessions.values().forEach(userSessions ->
                userSessions.values().forEach(set ->
                        set.forEach(session -> {
                            Object last = session.getAttributes().get("lastActiveTime");
                            long lastActive = last instanceof Long l ? l : now;
                            if (now - lastActive > heartbeatTimeoutMillis) {
                                try {
                                    session.close(HEARTBEAT_TIMEOUT);
                                } catch (IOException ignored) {
                                    // 已关闭
                                }
                            }
                        })));
        // 刷新存活会话在 Redis 中的活跃时间
        sessions.forEach((userId, userSessions) ->
                userSessions.keySet().forEach(sessionId -> {
                    try {
                        stringRedisTemplate.opsForHash().put(
                                RedisConstants.WS_SESSION_PREFIX + sessionId, "lastActiveAt", String.valueOf(now));
                    } catch (Exception ignored) {
                        // Redis 不可用忽略
                    }
                }));
    }
}
