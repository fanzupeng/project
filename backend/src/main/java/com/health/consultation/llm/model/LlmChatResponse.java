package com.health.consultation.llm.model;

import lombok.Builder;
import lombok.Data;

/**
 * 大模型对话响应（非流式）
 */
@Data
@Builder
public class LlmChatResponse {

    private boolean ok;

    private String content;

    private String provider;

    /** LLM token 用量（用于成本 / 留痕） */
    private Integer tokenCount;

    private String error;
}
