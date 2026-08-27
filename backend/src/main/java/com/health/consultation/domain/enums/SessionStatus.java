package com.health.consultation.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 问诊会话状态
 */
@Getter
@AllArgsConstructor
public enum SessionStatus {

    ACTIVE(1, "进行中"),
    FINISHED(2, "已结束"),
    CANCELLED(3, "已取消");

    private final Integer code;
    private final String desc;
}
