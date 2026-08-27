package com.health.consultation.llm;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 大模型提供商枚举
 */
@Getter
@AllArgsConstructor
public enum LlmProvider {

    DEEPSEEK("deepseek", "DeepSeek"),
    ZHIPU("zhipu", "智谱 GLM");

    private final String code;
    private final String desc;
}
