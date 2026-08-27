package com.health.consultation.domain.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * 问卷提交请求
 */
@Data
public class QuestionnaireSubmitDTO {

    @NotNull(message = "问卷模板不能为空")
    private Long templateId;

    /** 用户主诉描述 */
    private String symptomDesc;

    /** 题目答案列表 */
    private List<AnswerItem> answers;

    @Data
    public static class AnswerItem {

        @NotNull(message = "题目 ID 不能为空")
        private Long questionId;

        /** 单选/文本/评分为字符串，多选为 JSON 数组字符串 */
        private String answer;
    }
}
