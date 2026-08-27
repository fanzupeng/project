package com.health.consultation.websocket;

/**
 * WebSocket 统一消息帧（JSON 序列化由 Jackson 完成）
 *
 * <pre>
 * type: ready | ping | pong | user | chunk | done | error
 * content: 内容（chunk/error/user 时有值，ready/done/ping/pong 为 null）
 * sessionId: 绑定的问诊会话 ID
 * timestamp: 时间戳（毫秒）
 * </pre>
 */
public record WsFrame(String type, String content, Long sessionId, long timestamp) {

    public static WsFrame of(String type, String content, Long sessionId) {
        return new WsFrame(type, content, sessionId, System.currentTimeMillis());
    }
}
