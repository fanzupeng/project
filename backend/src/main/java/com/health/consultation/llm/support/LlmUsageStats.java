package com.health.consultation.llm.support;

import com.health.consultation.llm.LlmProvider;
import com.health.consultation.llm.model.LlmStatsVO;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 大模型调用统计（进程内计数，重启清零；如需持久化可改为 Redis/DB 存储）
 */
@Component
public class LlmUsageStats {

    private final Map<LlmProvider, ProviderStat> stats = new ConcurrentHashMap<>();

    /** 记录一次调用开始（计数调用次数） */
    public void recordAttempt(LlmProvider provider) {
        stat(provider).totalCalls.incrementAndGet();
    }

    /** 记录一次调用结果 */
    public void recordResult(LlmProvider provider, boolean success) {
        ProviderStat s = stat(provider);
        if (success) {
            s.successCalls.incrementAndGet();
        } else {
            s.failedCalls.incrementAndGet();
        }
    }

    /** 累计 token 用量 */
    public void recordTokens(LlmProvider provider, int tokens) {
        if (tokens > 0) {
            stat(provider).totalTokens.addAndGet(tokens);
        }
    }

    public List<LlmStatsVO> snapshot() {
        return stats.entrySet().stream()
                .map(e -> toVO(e.getKey(), e.getValue()))
                .toList();
    }

    private ProviderStat stat(LlmProvider provider) {
        return stats.computeIfAbsent(provider, k -> new ProviderStat());
    }

    private LlmStatsVO toVO(LlmProvider provider, ProviderStat s) {
        long total = s.totalCalls.get();
        double rate = total == 0 ? 0D : (double) s.successCalls.get() / total;
        return LlmStatsVO.builder()
                .provider(provider.name())
                .totalCalls(total)
                .successCalls(s.successCalls.get())
                .failedCalls(s.failedCalls.get())
                .totalTokens(s.totalTokens.get())
                .successRate(Math.round(rate * 10000) / 100.0)
                .build();
    }

    @Getter
    private static class ProviderStat {

        private final AtomicLong totalCalls = new AtomicLong();
        private final AtomicLong successCalls = new AtomicLong();
        private final AtomicLong failedCalls = new AtomicLong();
        private final AtomicLong totalTokens = new AtomicLong();
    }
}
