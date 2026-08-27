package com.health.consultation.llm;

import com.health.consultation.llm.config.LlmProperties;
import com.health.consultation.llm.model.ChatMessage;
import com.health.consultation.llm.model.LlmChatRequest;
import com.health.consultation.llm.model.LlmChatResponse;
import com.health.consultation.llm.model.LlmStatsVO;
import com.health.consultation.llm.support.LlmUsageStats;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 大模型统一门面（业务层唯一入口）：
 * - 按配置选择主提供商，失败时自动降级到备用提供商（{@link LlmProperties#isFallbackEnabled()}）
 * - 统计调用次数 / 成功率 / token 用量
 * - 提供「症状预判」「科室推荐」等场景化方法
 */
@Slf4j
@Service
public class LlmGateway {

    private final LlmService primary;
    private final LlmService fallback;
    private final LlmUsageStats stats;

    public LlmGateway(List<LlmService> services, LlmProperties props, LlmUsageStats stats) {
        Map<String, LlmService> byCode = services.stream()
                .collect(Collectors.toMap(s -> s.provider().getCode(), Function.identity()));

        this.primary = byCode.get(props.getProvider().toLowerCase());
        if (this.primary == null) {
            throw new IllegalStateException("未配置的大模型提供商: " + props.getProvider());
        }

        String fallbackCode = props.getFallbackProvider();
        if (!fallbackCode.isBlank()) {
            this.fallback = byCode.get(fallbackCode.toLowerCase());
        } else {
            this.fallback = primary.provider() == LlmProvider.DEEPSEEK
                    ? byCode.get(LlmProvider.ZHIPU.getCode())
                    : byCode.get(LlmProvider.DEEPSEEK.getCode());
        }
        this.stats = stats;
    }

    public LlmProvider currentProvider() {
        return primary.provider();
    }

    // ------------------------------------------------------------------
    // 同步对话（主提供商失败 → 降级备用）
    // ------------------------------------------------------------------
    public LlmChatResponse chat(List<ChatMessage> messages) {
        LlmChatResponse resp = doChat(primary, messages);
        if (!resp.isOk() && fallback != null && fallback != primary) {
            log.warn("[LlmGateway] {} 调用失败，降级到 {} : {}",
                    primary.provider(), fallback.provider(), resp.getError());
            resp = doChat(fallback, messages);
        }
        return resp;
    }

    private LlmChatResponse doChat(LlmService service, List<ChatMessage> messages) {
        stats.recordAttempt(service.provider());
        try {
            LlmChatResponse resp = service.chat(LlmChatRequest.builder().messages(messages).build());
            stats.recordResult(service.provider(), resp.isOk());
            if (resp.getTokenCount() != null) {
                stats.recordTokens(service.provider(), resp.getTokenCount());
            }
            return resp;
        } catch (Exception e) {
            stats.recordResult(service.provider(), false);
            log.error("[LlmGateway] {} 调用异常", service.provider(), e);
            return LlmChatResponse.builder()
                    .provider(service.provider().name())
                    .ok(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    // ------------------------------------------------------------------
    // 流式对话（SSE；主提供商流异常 → 降级备用）
    // ------------------------------------------------------------------
    public Flux<String> stream(List<ChatMessage> messages) {
        LlmService target = primary;
        LlmChatRequest request = LlmChatRequest.builder().messages(messages).build();

        stats.recordAttempt(target.provider());
        Flux<String> flux = target.stream(request);

        if (fallback != null && fallback != primary) {
            flux = flux.onErrorResume(e -> {
                stats.recordResult(target.provider(), false);
                log.warn("[LlmGateway] {} 流式调用异常，降级到 {} : {}",
                        target.provider(), fallback.provider(), e.getMessage());
                stats.recordAttempt(fallback.provider());
                return fallback.stream(request)
                        .doOnError(e2 -> stats.recordResult(fallback.provider(), false));
            });
        }
        return flux.doOnComplete(() -> stats.recordResult(target.provider(), true));
    }

    // ------------------------------------------------------------------
    // 场景化方法
    // ------------------------------------------------------------------

    /** 症状预判：根据症状描述给出可能方向与追问点 */
    public LlmChatResponse predictSymptoms(String symptomDesc) {
        return chat(LlmPrompts.buildPredictMessages(symptomDesc));
    }

    /** 科室推荐：根据对话内容推荐就诊科室 */
    public LlmChatResponse recommendDept(String transcript) {
        return chat(LlmPrompts.buildDeptRecommendMessages(transcript));
    }

    /** 调用统计快照 */
    public List<LlmStatsVO> stats() {
        return stats.snapshot();
    }
}
