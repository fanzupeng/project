package com.health.consultation.llm.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * 大模型对话请求
 */
@Data
@Builder
public class LlmChatRequest {

    /** 为空时使用各客户端默认模型 */
    private String model;

    private List<ChatMessage> messages;

    private Double temperature;

    private Integer maxTokens;
}
