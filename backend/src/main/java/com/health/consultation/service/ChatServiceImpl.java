package com.health.consultation.service;

import com.health.consultation.common.exception.BusinessException;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.entity.ConsultationMessage;
import com.health.consultation.domain.entity.ConsultationSession;
import com.health.consultation.domain.enums.MessageRole;
import com.health.consultation.domain.enums.SessionStatus;
import com.health.consultation.domain.vo.ChatMessageVO;
import com.health.consultation.llm.LlmGateway;
import com.health.consultation.llm.LlmPrompts;
import com.health.consultation.llm.model.ChatMessage;
import com.health.consultation.llm.model.LlmChatResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 实时问诊对话服务实现：消息持久化到 consultation_message，医疗留痕
 */
@Service
@RequiredArgsConstructor
public class ChatServiceImpl implements ChatService {

    private final ConsultationSessionService sessionService;
    private final ConsultationMessageService messageService;
    private final LlmGateway llmGateway;

    @Override
    public LlmChatResponse send(Long sessionId, String userMessage) {
        requireActiveSession(sessionId);
        insertMessage(sessionId, MessageRole.USER, userMessage, null);

        LlmChatResponse resp = llmGateway.chat(buildLLMMessages(sessionId));
        if (resp.isOk()) {
            insertMessage(sessionId, MessageRole.AI, resp.getContent(), resp.getTokenCount());
        }
        return resp;
    }

    @Override
    public Flux<String> stream(Long sessionId, String userMessage) {
        requireActiveSession(sessionId);
        insertMessage(sessionId, MessageRole.USER, userMessage, null);

        StringBuilder acc = new StringBuilder();
        return llmGateway.stream(buildLLMMessages(sessionId))
                .doOnNext(acc::append)
                .doOnComplete(() -> {
                    if (acc.length() > 0) {
                        insertMessage(sessionId, MessageRole.AI, acc.toString(), null);
                    }
                });
    }

    @Override
    public List<ChatMessageVO> history(Long sessionId) {
        requireSessionOwnership(sessionId);
        return messageService.listBySession(sessionId).stream()
                .map(m -> {
                    ChatMessageVO vo = new ChatMessageVO();
                    vo.setRole(MessageRole.AI.getCode().equals(m.getRole()) ? "assistant" : "user");
                    vo.setContent(m.getContent());
                    vo.setMsgTime(m.getMsgTime());
                    return vo;
                }).toList();
    }

    /** 构建 LLM 上下文：系统人设 + 数据库中的历史对话 */
    private List<ChatMessage> buildLLMMessages(Long sessionId) {
        List<ChatMessage> messages = new ArrayList<>();
        messages.add(LlmPrompts.systemPersona());
        messageService.listBySession(sessionId).forEach(m ->
                messages.add(new ChatMessage(
                        MessageRole.AI.getCode().equals(m.getRole()) ? "assistant" : "user",
                        m.getContent())));
        return messages;
    }

    private void insertMessage(Long sessionId, MessageRole role, String content, Integer tokenCount) {
        ConsultationMessage message = new ConsultationMessage();
        message.setSessionId(sessionId);
        message.setRole(role.getCode());
        message.setContent(content);
        message.setTokenCount(tokenCount);
        message.setMsgTime(LocalDateTime.now());
        message.setCreateTime(LocalDateTime.now());
        messageService.save(message);
    }

    private ConsultationSession requireActiveSession(Long sessionId) {
        ConsultationSession session = requireSessionOwnership(sessionId);
        if (SessionStatus.FINISHED.getCode().equals(session.getStatus())
                || SessionStatus.CANCELLED.getCode().equals(session.getStatus())) {
            throw new BusinessException("会话已结束，无法继续对话");
        }
        return session;
    }

    private ConsultationSession requireSessionOwnership(Long sessionId) {
        ConsultationSession session = sessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException("会话不存在");
        }
        return session;
    }
}
