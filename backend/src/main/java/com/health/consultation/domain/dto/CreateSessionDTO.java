package com.health.consultation.domain.dto;

import lombok.Data;

/**
 * 创建问诊会话请求（在线咨询入口）
 */
@Data
public class CreateSessionDTO {

    /** 主诉描述（选填） */
    private String symptomDesc;
}
