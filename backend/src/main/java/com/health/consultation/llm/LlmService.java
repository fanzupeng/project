package com.health.consultation.llm;

import com.health.consultation.llm.model.LlmChatRequest;
import com.health.consultation.llm.model.LlmChatResponse;
import reactor.core.publisher.Flux;

/**
 * 大模型统一服务接口（SPI）：
 * 每个提供商实现一个实现类，注册为 Spring Bean，由 {@link LlmGateway} 按配置选型与降级。
 * 支持同步（chat）与流式（stream/SSE）两种响应模式。
 */
public interface LlmService {

    /** 提供商标识 */
    LlmProvider provider();

    /** 同步对话 */
    LlmChatResponse chat(LlmChatRequest request);

    /** 流式对话：返回内容增量片段（SSE） */
    Flux<String> stream(LlmChatRequest request);
}
