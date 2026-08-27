package com.health.consultation.websocket;

import com.health.consultation.common.utils.JwtUtils;
import com.health.consultation.domain.entity.ConsultationSession;
import com.health.consultation.service.ConsultationSessionService;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

/**
 * WebSocket 握手拦截器：校验 JWT 身份 + 会话归属，并将 userId/sessionId 绑定到会话属性。
 * 连接：ws://host/ws/chat?token=&lt;jwt&gt;&amp;sessionId=&lt;问诊会话ID&gt;
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthHandshakeInterceptor implements HandshakeInterceptor {

    private final JwtUtils jwtUtils;
    private final ConsultationSessionService sessionService;

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        MultiValueMap<String, String> params = UriComponentsBuilder.fromUri(request.getURI()).build().getQueryParams();
        String token = params.getFirst("token");
        String sessionIdStr = params.getFirst("sessionId");
        if (token == null || sessionIdStr == null) {
            return reject(response);
        }
        try {
            Claims claims = jwtUtils.parseToken(token);
            Long userId = Long.valueOf(claims.getSubject());
            Long sessionId = Long.valueOf(sessionIdStr);

            ConsultationSession session = sessionService.getById(sessionId);
            if (session == null || !session.getUserId().equals(userId)) {
                return reject(response);
            }
            attributes.put("userId", userId);
            attributes.put("sessionId", sessionId);
            attributes.put("lastActiveTime", System.currentTimeMillis());
            return true;
        } catch (Exception e) {
            log.warn("[WS] 握手鉴权失败: {}", e.getMessage());
            return reject(response);
        }
    }

    private boolean reject(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return false;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // 无需处理
    }
}
