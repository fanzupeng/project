package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.common.annotation.RateLimit;
import com.health.consultation.domain.dto.ChatRequestDTO;
import com.health.consultation.domain.vo.ChatMessageVO;
import com.health.consultation.llm.model.LlmChatResponse;
import com.health.consultation.service.ChatService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI 问诊对话接口（非流式；实时流式走 WebSocket /ws/chat）
 */
@Validated
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @RateLimit(key = "chat", limit = 20, windowSeconds = 60)
    @PostMapping("/send")
    public Result<LlmChatResponse> send(@Valid @RequestBody ChatRequestDTO dto) {
        return Result.success(chatService.send(dto.getSessionId(), dto.getContent()));
    }

    @GetMapping("/history")
    public Result<List<ChatMessageVO>> history(@RequestParam @Positive Long sessionId) {
        return Result.success(chatService.history(sessionId));
    }
}
