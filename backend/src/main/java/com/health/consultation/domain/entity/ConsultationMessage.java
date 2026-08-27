package com.health.consultation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问诊消息：用户/AI 对话记录（持久化，满足医疗留痕）
 */
@Data
@TableName("consultation_message")
public class ConsultationMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sessionId;

    /** 角色 USER / AI */
    private String role;

    private String content;

    /** LLM token 用量 */
    private Integer tokenCount;

    /** 消息时间戳 */
    private LocalDateTime msgTime;

    private LocalDateTime createTime;

    @TableLogic
    private Integer deleted;
}
