package com.health.consultation.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.consultation.common.constant.RedisConstants;
import com.health.consultation.common.redis.RedisCacheUtil;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.service.ChatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * AI 问诊对话 WebSocket 处理器
 *
 * 连接：ws://host/ws/chat?token=&lt;jwt&gt;&amp;sessionId=&lt;问诊会话ID&gt;
 * 身份与会话归属由 {@link AuthHandshakeInterceptor} 在握手阶段校验并绑定。
 *
 * 帧协议（统一 JSON，含时间戳，见 {@link WsFrame}）：
 *  - 客户端 → 服务端：{type:"user"|"ping", sessionId, content}
 *  - 服务端 → 客户端：{type:"ready"|"chunk"|"done"|"error"|"pong", content, sessionId, timestamp}
 *
 * 流式链路：用户消息 → ChatService.stream() 订阅 LLM SSE → 逐 chunk 推送；
 * 完整回复结束后由 ChatService 持久化 AI 消息，再发送 done 帧。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final CloseStatus NOT_AUTHENTICATED = new CloseStatus(4401, "未授权");

    private final ChatService chatService;
    private final ChatSessionManager sessionManager;
    private final RedisCacheUtil redisCacheUtil;
    private final ObjectMapper objectMapper;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get("userId");
        Long sessionId = (Long) session.getAttributes().get("sessionId");
        if (userId == null || sessionId == null) {
            close(session, NOT_AUTHENTICATED);
            return;
        }
        touch(session);
        sessionManager.add(userId, sessionId, session);
        send(session, WsFrame.of("ready", null, sessionId));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long userId = (Long) session.getAttributes().get("userId");
        Long sessionId = (Long) session.getAttributes().get("sessionId");
        if (userId == null || sessionId == null) {
            send(session, WsFrame.of("error", "未授权的连接", sessionId));
            return;
        }
        touch(session);
        // WS 请求不经 JwtInterceptor，这里用握手时绑定的 userId 补充用户上下文，
        // 供 ChatServiceImpl 的会话归属校验（UserContext ThreadLocal）使用
        UserContext.set(userId, null);
        try {
            JsonNode node;
            try {
                node = objectMapper.readTree(message.getPayload());
            } catch (Exception e) {
                send(session, WsFrame.of("error", "消息格式非法", sessionId));
                return;
            }

            String type = node.path("type").asText("user");
            // 应用层心跳
            if ("ping".equalsIgnoreCase(type)) {
                send(session, WsFrame.of("pong", null, sessionId));
                return;
            }
            if (!"user".equalsIgnoreCase(type)) {
                send(session, WsFrame.of("error", "不支持的消息类型", sessionId));
                return;
            }
            String content = node.path("content").asText();
            if (content.isBlank()) {
                send(session, WsFrame.of("error", "消息内容不能为空", sessionId));
                return;
            }
            // 大模型调用限流（按用户，60s 窗口 30 次）
            if (!redisCacheUtil.tryAcquire(RedisConstants.RATE_LIMIT_PREFIX + "ws:chat:u" + userId, 30, 60)) {
                send(session, WsFrame.of("error", "请求过于频繁，请稍后再试", sessionId));
                return;
            }

            try {
                // 用户消息已入库，流式转发增量，完成时 AI 消息持久化后发送 done
                chatService.stream(sessionId, content)
                        .subscribe(
                                chunk -> send(session, WsFrame.of("chunk", chunk, sessionId)),
                                err -> send(session, WsFrame.of("error",
                                        err.getMessage() == null ? "服务异常" : err.getMessage(), sessionId)),
                                () -> send(session, WsFrame.of("done", null, sessionId))
                        );
            } catch (Exception e) {
                send(session, WsFrame.of("error",
                        e.getMessage() == null ? "服务异常" : e.getMessage(), sessionId));
            }
        } finally {
            UserContext.clear();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get("userId");
        Long sessionId = (Long) session.getAttributes().get("sessionId");
        if (userId != null && sessionId != null) {
            sessionManager.remove(userId, sessionId, session);
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        log.warn("[WS] 传输异常 sessionId={} : {}", session.getAttributes().get("sessionId"), exception.getMessage());
    }

    private void touch(WebSocketSession session) {
        session.getAttributes().put("lastActiveTime", System.currentTimeMillis());
    }

    private void send(WebSocketSession session, WsFrame frame) {
        try {
            if (session.isOpen()) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(frame)));
            }
        } catch (Exception e) {
            log.warn("[WS] 发送帧失败 sessionId={} : {}", session.getAttributes().get("sessionId"), e.getMessage());
        }
    }

    private void close(WebSocketSession session, CloseStatus status) {
        try {
            session.close(status);
        } catch (Exception ignored) {
            // 已关闭
        }
    }
}
