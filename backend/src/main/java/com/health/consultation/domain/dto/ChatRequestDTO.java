package com.health.consultation.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * AI 对话请求（REST 非流式）
 */
@Data
public class ChatRequestDTO {

    @NotNull(message = "会话 ID 不能为空")
    private Long sessionId;

    @NotBlank(message = "消息内容不能为空")
    private String content;
}
