package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.common.annotation.RateLimit;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.dto.CreateSessionDTO;
import com.health.consultation.domain.vo.ConsultationReportVO;
import com.health.consultation.service.ConsultationService;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 问诊会话 / 报告接口
 */
@Validated
@RestController
@RequestMapping("/api/consultation")
@RequiredArgsConstructor
public class ConsultationController {

    private final ConsultationService consultationService;

    /** 创建在线咨询会话 */
    @PostMapping("/session")
    public Result<Long> createSession(@RequestBody CreateSessionDTO dto) {
        Long sessionId = consultationService.createSession(
                UserContext.getUserId(), null, dto.getSymptomDesc(), null);
        return Result.success(sessionId);
    }

    @GetMapping("/list")
    public Result<List<ConsultationReportVO>> list() {
        return Result.success(consultationService.myReports());
    }

    @GetMapping("/{id}")
    public Result<ConsultationReportVO> detail(@PathVariable @Positive Long id) {
        return Result.success(consultationService.getReport(id));
    }

    @RateLimit(key = "llm:report", limit = 10, windowSeconds = 60)
    @PostMapping("/{id}/regenerate")
    public Result<Void> regenerate(@PathVariable @Positive Long id) {
        consultationService.generateReportAsync(id);
        return Result.success();
    }

    /** 结束在线咨询会话：基于症状字典推荐科室并归档 */
    @RateLimit(key = "llm:finish", limit = 10, windowSeconds = 60)
    @PostMapping("/{id}/finish")
    public Result<ConsultationReportVO> finish(@PathVariable @Positive Long id) {
        return Result.success(consultationService.finishChatSession(id));
    }
}
