package com.health.consultation.service;

import com.health.consultation.domain.dto.QuestionnaireSubmitDTO;
import com.health.consultation.domain.vo.QuestionnaireVO;

/**
 * 前置问诊问卷服务
 */
public interface QuestionnaireService {

    /** 获取当前启用的问卷模板 */
    QuestionnaireVO getActiveTemplate();

    /** 提交问卷，创建问诊会话并异步生成报告，返回会话 ID */
    Long submit(QuestionnaireSubmitDTO dto);
}
