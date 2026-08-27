package com.health.consultation.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.health.consultation.common.exception.BusinessException;
import com.health.consultation.common.utils.UserContext;
import com.health.consultation.domain.dto.QuestionnaireSubmitDTO;
import com.health.consultation.domain.entity.QuestionnaireQuestion;
import com.health.consultation.domain.entity.QuestionnaireTemplate;
import com.health.consultation.domain.vo.QuestionnaireVO;
import com.health.consultation.mapper.QuestionnaireQuestionMapper;
import com.health.consultation.mapper.QuestionnaireTemplateMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 前置问诊问卷服务实现
 */
@Service
@RequiredArgsConstructor
public class QuestionnaireServiceImpl implements QuestionnaireService {

    private final QuestionnaireTemplateMapper templateMapper;
    private final QuestionnaireQuestionMapper questionMapper;
    private final ConsultationService consultationService;

    @Override
    public QuestionnaireVO getActiveTemplate() {
        QuestionnaireTemplate template = templateMapper.selectOne(
                new LambdaQueryWrapper<QuestionnaireTemplate>()
                        .eq(QuestionnaireTemplate::getStatus, 1)
                        .last("LIMIT 1"));
        if (template == null) {
            throw new BusinessException("暂无启用的问诊问卷");
        }
        List<QuestionnaireQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<QuestionnaireQuestion>()
                        .eq(QuestionnaireQuestion::getTemplateId, template.getId())
                        .orderByAsc(QuestionnaireQuestion::getSort));

        QuestionnaireVO vo = new QuestionnaireVO();
        vo.setId(template.getId());
        vo.setName(template.getName());
        vo.setDescription(template.getDescription());
        vo.setQuestions(questions.stream().map(q -> {
            QuestionnaireVO.QuestionVO qv = new QuestionnaireVO.QuestionVO();
            qv.setId(q.getId());
            qv.setQuestionText(q.getQuestionText());
            qv.setQuestionType(q.getQuestionType());
            qv.setOptions(JSONUtil.isTypeJSONArray(q.getOptions()) ? JSONUtil.toList(q.getOptions(), String.class) : null);
            qv.setRequired(q.getRequired());
            qv.setSort(q.getSort());
            return qv;
        }).collect(Collectors.toList()));
        return vo;
    }

    @Override
    public Long submit(QuestionnaireSubmitDTO dto) {
        QuestionnaireTemplate template = templateMapper.selectById(dto.getTemplateId());
        if (template == null || template.getStatus() == null || template.getStatus() != 1) {
            throw new BusinessException("问卷模板不存在或已停用");
        }
        // 创建问诊会话，答案快照入会话表
        Long sessionId = consultationService.createSession(
                UserContext.getUserId(), dto.getTemplateId(), dto.getSymptomDesc(), JSONUtil.toJsonStr(dto.getAnswers()));
        // 异步调用大模型生成报告，不阻塞请求
        consultationService.generateReportAsync(sessionId);
        return sessionId;
    }
}
