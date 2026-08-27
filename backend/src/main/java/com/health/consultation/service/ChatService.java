package com.health.consultation.service;

import com.health.consultation.domain.vo.ChatMessageVO;
import com.health.consultation.llm.model.LlmChatResponse;
import reactor.core.publisher.Flux;

import java.util.List;

/**
 * AI 实时问诊对话服务
 */
public interface ChatService {

    /** 非流式对话（REST 接口使用），消息持久化到数据库 */
    LlmChatResponse send(Long sessionId, String userMessage);

    /** 流式对话（WebSocket 使用，返回内容增量），消息持久化到数据库 */
    Flux<String> stream(Long sessionId, String userMessage);

    /** 会话历史（时间正序） */
    List<ChatMessageVO> history(Long sessionId);
}
