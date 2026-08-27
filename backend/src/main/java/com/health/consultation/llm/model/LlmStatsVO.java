package com.health.consultation.llm.model;

import lombok.Builder;
import lombok.Data;

/**
 * 大模型调用统计 VO
 */
@Data
@Builder
public class LlmStatsVO {

    private String provider;

    private long totalCalls;

    private long successCalls;

    private long failedCalls;

    private long totalTokens;

    /** 成功率 0~1 */
    private double successRate;
}
