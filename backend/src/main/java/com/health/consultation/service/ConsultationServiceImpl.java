package com.health.consultation.service;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.health.consultation.common.exception.BusinessException;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.dto.QuestionnaireSubmitDTO;
import com.health.consultation.domain.entity.ConsultationMessage;
import com.health.consultation.domain.entity.ConsultationSession;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.QuestionnaireQuestion;
import com.health.consultation.domain.enums.MessageRole;
import com.health.consultation.domain.enums.ReportStatus;
import com.health.consultation.domain.enums.SessionStatus;
import com.health.consultation.domain.vo.ChatMessageVO;
import com.health.consultation.domain.vo.ConsultationReportVO;
import com.health.consultation.llm.LlmGateway;
import com.health.consultation.llm.LlmPrompts;
import com.health.consultation.llm.model.ChatMessage;
import com.health.consultation.llm.model.LlmChatResponse;
import com.health.consultation.mapper.QuestionnaireQuestionMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 问诊会话编排服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsultationServiceImpl implements ConsultationService {

    private static final DateTimeFormatter CODE_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final ConsultationSessionService sessionService;
    private final ConsultationMessageService messageService;
    private final DepartmentDictService departmentDictService;
    private final SymptomDictService symptomDictService;
    private final QuestionnaireQuestionMapper questionMapper;
    private final LlmGateway llmGateway;
    private final ObjectMapper objectMapper;

    @Override
    public Long createSession(Long userId, Long templateId, String symptomDesc, String answersJson) {
        ConsultationSession session = new ConsultationSession();
        session.setSessionCode("QZ" + LocalDateTime.now().format(CODE_FMT) + RandomUtil.randomNumbers(4));
        session.setUserId(userId);
        session.setTemplateId(templateId);
        session.setSymptomDesc(symptomDesc);
        session.setAnswersJson(answersJson);
        session.setStartTime(LocalDateTime.now());
        session.setReportStatus(ReportStatus.NONE.getCode());
        session.setStatus(SessionStatus.ACTIVE.getCode());
        session.setCreateTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionService.save(session);
        return session.getId();
    }

    @Override
    @Async("llmExecutor")
    public void generateReportAsync(Long sessionId) {
        ConsultationSession session = sessionService.getById(sessionId);
        if (session == null) {
            return;
        }
        session.setReportStatus(ReportStatus.PROCESSING.getCode());
        sessionService.updateById(session);

        try {
            List<QuestionnaireQuestion> questions = questionMapper.selectList(
                    new LambdaQueryWrapper<QuestionnaireQuestion>()
                            .eq(QuestionnaireQuestion::getTemplateId, session.getTemplateId())
                            .orderByAsc(QuestionnaireQuestion::getSort));
            List<QuestionnaireSubmitDTO.AnswerItem> answers =
                    JSONUtil.isTypeJSONArray(session.getAnswersJson())
                            ? JSONUtil.toList(session.getAnswersJson(), QuestionnaireSubmitDTO.AnswerItem.class)
                            : new ArrayList<>();

            List<ChatMessage> messages = LlmPrompts.buildReportMessages(session.getSymptomDesc(), questions, answers);
            LlmChatResponse resp = llmGateway.chat(messages);

            if (resp.isOk()) {
                ReportMeta meta = parseReport(resp.getContent());
                session.setSummary(meta.reportText());
                session.setRiskLevel(meta.riskLevel());
                session.setDeptName(meta.deptSuggestion());
                session.setFinalDeptId(resolveDeptId(meta.deptSuggestion()));
                session.setReportStatus(ReportStatus.DONE.getCode());
            } else {
                session.setReportStatus(ReportStatus.FAILED.getCode());
                session.setSummary("报告生成失败：" + resp.getError());
            }
        } catch (Exception e) {
            log.error("[Report] 生成报告异常 sessionId={}", sessionId, e);
            session.setReportStatus(ReportStatus.FAILED.getCode());
            session.setSummary("报告生成异常：" + e.getMessage());
        }
        session.setStatus(SessionStatus.FINISHED.getCode());
        session.setEndTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionService.updateById(session);
    }

    @Override
    public ConsultationReportVO getReport(Long sessionId) {
        ConsultationSession session = sessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException("问诊记录不存在");
        }
        return toVO(session, true);
    }

    @Override
    public List<ConsultationReportVO> myReports() {
        Page<ConsultationSession> page = new Page<>(1, 20);
        IPage<ConsultationSession> result = sessionService.page(page,
                new LambdaQueryWrapper<ConsultationSession>()
                        .eq(ConsultationSession::getUserId, UserContext.getUserId())
                        .orderByDesc(ConsultationSession::getCreateTime));
        return result.getRecords().stream().map(s -> toVO(s, false)).toList();
    }

    @Override
    public ConsultationReportVO finishChatSession(Long sessionId) {
        ConsultationSession session = sessionService.getById(sessionId);
        if (session == null || !session.getUserId().equals(UserContext.getUserId())) {
            throw new BusinessException("会话不存在");
        }
        if (SessionStatus.FINISHED.getCode().equals(session.getStatus())) {
            return toVO(session, true);
        }
        // 基于症状字典对全部对话内容做科室推荐
        String text = messageService.listBySession(sessionId).stream()
                .map(ConsultationMessage::getContent)
                .collect(Collectors.joining(" "));
        if (StrUtil.isNotBlank(session.getSymptomDesc())) {
            text += " " + session.getSymptomDesc();
        }
        DepartmentDict dept = symptomDictService.matchDept(text);
        if (dept != null) {
            session.setFinalDeptId(dept.getId());
            session.setDeptName(dept.getDeptName());
        }
        session.setStatus(SessionStatus.FINISHED.getCode());
        session.setEndTime(LocalDateTime.now());
        session.setUpdateTime(LocalDateTime.now());
        sessionService.updateById(session);
        return toVO(session, true);
    }

    private Long resolveDeptId(String deptName) {
        DepartmentDict dept = departmentDictService.findByName(deptName);
        return dept == null ? null : dept.getId();
    }

    private ConsultationReportVO toVO(ConsultationSession session, boolean withMessages) {
        ConsultationReportVO vo = new ConsultationReportVO();
        vo.setId(session.getId());
        vo.setSessionCode(session.getSessionCode());
        vo.setStatus(session.getStatus());
        vo.setReportStatus(session.getReportStatus());
        vo.setSymptomDesc(session.getSymptomDesc());
        vo.setDeptName(session.getDeptName());
        vo.setRiskLevel(session.getRiskLevel());
        vo.setSummary(session.getSummary());
        vo.setStartTime(session.getStartTime());
        vo.setEndTime(session.getEndTime());
        if (withMessages) {
            vo.setMessages(messageService.listBySession(session.getId()).stream()
                    .map(this::toMessageVO).toList());
        }
        return vo;
    }

    private ChatMessageVO toMessageVO(ConsultationMessage message) {
        ChatMessageVO vo = new ChatMessageVO();
        vo.setRole(MessageRole.AI.getCode().equals(message.getRole()) ? "assistant" : "user");
        vo.setContent(message.getContent());
        vo.setMsgTime(message.getMsgTime());
        return vo;
    }

    /**
     * 解析大模型结构化 JSON 输出，失败时降级为全文展示
     */
    private ReportMeta parseReport(String content) {
        try {
            String cleaned = content.replace("```json", "").replace("```", "").trim();
            int start = cleaned.indexOf('{');
            int end = cleaned.lastIndexOf('}');
            if (start >= 0 && end > start) {
                cleaned = cleaned.substring(start, end + 1);
            }
            JsonNode node = objectMapper.readTree(cleaned);
            String risk = node.path("riskLevel").asText("待评估");
            String dept = node.path("deptSuggestion").asText("综合门诊");
            String reportText;
            if (node.path("report").isArray()) {
                List<String> lines = new ArrayList<>();
                node.path("report").forEach(n -> lines.add(n.asText()));
                reportText = String.join("\n", lines);
            } else {
                reportText = content;
            }
            return new ReportMeta(risk, dept, reportText);
        } catch (Exception e) {
            log.warn("[Report] 解析结构化输出失败，降级为全文：{}", e.getMessage());
            return new ReportMeta("待评估", "综合门诊", content);
        }
    }

    private record ReportMeta(String riskLevel, String deptSuggestion, String reportText) {
    }
}
