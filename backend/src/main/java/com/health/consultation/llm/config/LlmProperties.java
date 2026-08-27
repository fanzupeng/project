package com.health.consultation.llm.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 大模型统一接入配置（llm.*），全部来自 yml：
 * <pre>
 * llm:
 *   provider: deepseek | zhipu          # 当前启用提供商
 *   fallback-enabled: true              # 是否在主提供商失败时降级到备用
 *   timeout-seconds: 30                 # 连接 / 读取 / 响应 超时
 *   deepseek: { base-url, api-key, model }
 *   zhipu:    { base-url, api-key, model }
 * </pre>
 */
@Data
@Component
@ConfigurationProperties(prefix = "llm")
public class LlmProperties {

    /** 当前启用提供商：deepseek | zhipu */
    private String provider = "deepseek";

    /** 失败降级开关 */
    private boolean fallbackEnabled = false;

    /** 备用提供商；为空时自动取另一个 */
    private String fallbackProvider = "";

    /** 超时时间（连接 / 读取 / 响应共用） */
    private Duration timeout = Duration.ofSeconds(30);

    private Provider deepseek = new Provider();

    private Provider zhipu = new Provider();

    @Data
    public static class Provider {

        private String baseUrl;

        private String apiKey;

        private String model;
    }
}
