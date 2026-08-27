package com.health.consultation.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 题目类型
 */
@Getter
@AllArgsConstructor
public enum QuestionType {

    RADIO("RADIO", "单选"),
    CHECKBOX("CHECKBOX", "多选"),
    SCALE("SCALE", "评分尺"),
    TEXTAREA("TEXTAREA", "文本");

    private final String code;
    private final String desc;
}
