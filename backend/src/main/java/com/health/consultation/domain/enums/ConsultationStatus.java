package com.health.consultation.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 问诊记录状态
 */
@Getter
@AllArgsConstructor
public enum ConsultationStatus {

    SUBMITTING(0, "提交中"),
    PROCESSING(1, "报告生成中"),
    DONE(2, "已完成"),
    FAILED(3, "生成失败");

    private final Integer code;
    private final String desc;
}
