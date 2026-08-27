package com.health.consultation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问卷题目
 */
@Data
@TableName("qa_question")
public class QuestionnaireQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long templateId;

    private String questionText;

    /** RADIO / CHECKBOX / SCALE / TEXTAREA */
    private String questionType;

    /** 选项 JSON 数组字符串，如 ["头痛","发热"]；非选择题为 null */
    private String options;

    /** 1-必答 0-选答 */
    private Integer required;

    private Integer sort;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
