package com.health.consultation.llm;

import com.health.consultation.llm.config.LlmProperties;
import com.health.consultation.llm.support.AbstractOpenAIService;
import org.springframework.stereotype.Service;

/**
 * 智谱 GLM 接入实现（GLM v4 为 OpenAI 兼容协议）
 */
@Service
public class GlmServiceImpl extends AbstractOpenAIService {

    private final LlmProperties.Provider cfg;

    public GlmServiceImpl(LlmProperties props) {
        super(props);
        this.cfg = props.getZhipu();
    }

    @Override
    public LlmProvider provider() {
        return LlmProvider.ZHIPU;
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
