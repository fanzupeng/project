package com.health.consultation.llm;

import com.health.consultation.llm.config.LlmProperties;
import com.health.consultation.llm.support.AbstractOpenAIService;
import org.springframework.stereotype.Service;

/**
 * DeepSeek 接入实现
 */
@Service
public class DeepSeekServiceImpl extends AbstractOpenAIService {

    private final LlmProperties.Provider cfg;

    public DeepSeekServiceImpl(LlmProperties props) {
        super(props);
        this.cfg = props.getDeepseek();
    }

    @Override
    public LlmProvider provider() {
        return LlmProvider.DEEPSEEK;
    }

    @Override
    protected String baseUrl() {
        return cfg.getBaseUrl();
    }

    @Override
    protected String apiKey() {
        return cfg.getApiKey();
    }

    @Override
    protected String defaultModel() {
        return cfg.getModel();
    }
}
