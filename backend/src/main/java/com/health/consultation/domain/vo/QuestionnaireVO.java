package com.health.consultation.domain.vo;

import lombok.Data;

import java.util.List;

/**
 * 问卷模板 VO（含题目树）
 */
@Data
public class QuestionnaireVO {

    private Long id;

    private String name;

    private String description;

    private List<QuestionVO> questions;

    @Data
    public static class QuestionVO {

        private Long id;

        private String questionText;

        private String questionType;

        private List<String> options;

        private Integer required;

        private Integer sort;
    }
}
