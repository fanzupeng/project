package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.llm.LlmGateway;
import com.health.consultation.llm.model.LlmStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 大模型服务接口：调用统计查询
 */
@RestController
@RequestMapping("/api/llm")
@RequiredArgsConstructor
public class LlmController {

    private final LlmGateway llmGateway;

    /** 各提供商调用统计（进程内计数） */
    @GetMapping("/stats")
    public Result<List<LlmStatsVO>> stats() {
        return Result.success(llmGateway.stats());
    }
}
