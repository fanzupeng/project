package com.health.consultation.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 问诊消息角色
 */
@Getter
@AllArgsConstructor
public enum MessageRole {

    USER("USER", "用户"),
    AI("AI", "AI");

    private final String code;
    private final String desc;
}
