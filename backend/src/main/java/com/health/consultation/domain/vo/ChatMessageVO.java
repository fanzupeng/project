package com.health.consultation.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 对话消息 VO（role 为前端友好值 user / assistant）
 */
@Data
public class ChatMessageVO {

    private String role;

    private String content;

    private LocalDateTime msgTime;
}
