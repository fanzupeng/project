package com.health.consultation.config;

import com.health.consultation.websocket.AuthHandshakeInterceptor;
import com.health.consultation.websocket.ChatWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 配置：注册 AI 实时问诊对话通道（含握手身份校验拦截器）
 */
@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Autowired
    private ChatWebSocketHandler chatWebSocketHandler;

    @Autowired
    private AuthHandshakeInterceptor authHandshakeInterceptor;

    @Value("${websocket.chat.path}")
    private String chatPath;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // 握手阶段校验 token + 会话归属；setAllowedOrigins 生产环境需收紧为真实域名
        registry.addHandler(chatWebSocketHandler, chatPath)
                .addInterceptors(authHandshakeInterceptor)
                .setAllowedOrigins("*");
    }
}
