package com.health.consultation.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 问诊报告状态
 */
@Getter
@AllArgsConstructor
public enum ReportStatus {

    NONE(0, "未生成"),
    PROCESSING(1, "生成中"),
    DONE(2, "已完成"),
    FAILED(3, "生成失败");

    private final Integer code;
    private final String desc;
}
