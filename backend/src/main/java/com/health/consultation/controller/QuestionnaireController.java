package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.domain.dto.QuestionnaireSubmitDTO;
import com.health.consultation.domain.vo.QuestionnaireVO;
import com.health.consultation.service.QuestionnaireService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 前置问诊问卷接口
 */
@RestController
@RequestMapping("/api/questionnaire")
@RequiredArgsConstructor
public class QuestionnaireController {

    private final QuestionnaireService questionnaireService;

    @GetMapping("/current")
    public Result<QuestionnaireVO> current() {
        return Result.success(questionnaireService.getActiveTemplate());
    }

    @PostMapping("/submit")
    public Result<Long> submit(@Valid @RequestBody QuestionnaireSubmitDTO dto) {
        return Result.success(questionnaireService.submit(dto));
    }
}
