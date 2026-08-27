package com.health.consultation.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * WebSocket 心跳扫描任务：周期性检查连接活跃度，超时自动断开
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class HeartbeatTask {

    private final ChatSessionManager sessionManager;

    @Scheduled(fixedDelayString = "${websocket.heartbeat-interval-seconds:15}000")
    public void heartbeat() {
        try {
            sessionManager.scanAndCloseIdle();
        } catch (Exception e) {
            log.warn("[WS] 心跳扫描异常: {}", e.getMessage());
        }
    }
}
