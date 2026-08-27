package com.health.consultation.llm.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.consultation.llm.LlmService;
import com.health.consultation.llm.config.LlmProperties;
import com.health.consultation.llm.model.LlmChatRequest;
import com.health.consultation.llm.model.LlmChatResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.netty.http.client.HttpClient;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * OpenAI 兼容协议（/chat/completions）的 HTTP 调用骨架。
 * DeepSeek、智谱 GLM v4 均兼容该协议，实现类仅需提供 base-url / api-key / model。
 * - 同步：RestClient（连接 / 读取超时来自 {@link LlmProperties#getTimeout()}）
 * - 流式：WebClient + ServerSentEvent（响应超时来自 {@link LlmProperties#getTimeout()}）
 */
@Slf4j
public abstract class AbstractOpenAIService implements LlmService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final RestClient restClient;
    private final WebClient webClient;

    protected AbstractOpenAIService(LlmProperties props) {
        long timeoutMillis = props.getTimeout().toMillis();

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout((int) timeoutMillis);
        requestFactory.setReadTimeout((int) timeoutMillis);
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();

        HttpClient httpClient = HttpClient.create().responseTimeout(props.getTimeout());
        this.webClient = WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }

    protected abstract String baseUrl();

    protected abstract String apiKey();

    protected abstract String defaultModel();

    @Override
    public LlmChatResponse chat(LlmChatRequest request) {
        Map<String, Object> body = buildBody(request, false);
        try {
            JsonNode resp = restClient.post()
                    .uri(baseUrl() + "/chat/completions")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            String content = resp.path("choices").path(0).path("message").path("content").asText(null);
            Integer tokenCount = resp.path("usage").path("total_tokens").isNumber()
                    ? resp.path("usage").path("total_tokens").asInt()
                    : null;
            return LlmChatResponse.builder()
                    .provider(provider().name())
                    .ok(StringUtils.hasText(content))
                    .content(content)
                    .tokenCount(tokenCount)
                    .build();
        } catch (Exception e) {
            log.error("[{}] chat error: {}", provider(), e.getMessage(), e);
            return LlmChatResponse.builder()
                    .provider(provider().name())
                    .ok(false)
                    .error(e.getMessage())
                    .build();
        }
    }

    @Override
    public Flux<String> stream(LlmChatRequest request) {
        Map<String, Object> body = buildBody(request, true);
        return webClient.post()
                .uri(baseUrl() + "/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey())
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(body)
                .retrieve()
                .bodyToFlux(new ParameterizedTypeReference<ServerSentEvent<String>>() {
                })
                .mapNotNull(ServerSentEvent::data)
                .takeUntil("[DONE]"::equals)
                .filter(data -> !"[DONE]".equals(data))
                .mapNotNull(this::extractDelta);
    }

    private Map<String, Object> buildBody(LlmChatRequest request, boolean stream) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", StringUtils.hasText(request.getModel()) ? request.getModel() : defaultModel());
        body.put("messages", request.getMessages());
        body.put("temperature", request.getTemperature() == null ? 0.7 : request.getTemperature());
        if (request.getMaxTokens() != null) {
            body.put("max_tokens", request.getMaxTokens());
        }
        body.put("stream", stream);
        return body;
    }

    private String extractDelta(String data) {
        try {
            JsonNode node = OBJECT_MAPPER.readTree(data);
            String delta = node.path("choices").path(0).path("delta").path("content").asText(null);
            return StringUtils.hasText(delta) ? delta : null;
        } catch (Exception e) {
            return null;
        }
    }
}
