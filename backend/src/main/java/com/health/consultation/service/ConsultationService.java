package com.health.consultation.service;

import com.health.consultation.domain.vo.ConsultationReportVO;

import java.util.List;

/**
 * 问诊会话编排服务
 */
public interface ConsultationService {

    /** 创建问诊会话（问卷 / 在线咨询通用） */
    Long createSession(Long userId, Long templateId, String symptomDesc, String answersJson);

    /** 异步调用大模型生成问诊报告 */
    void generateReportAsync(Long sessionId);

    /** 查询会话详情（含对话记录，校验归属） */
    ConsultationReportVO getReport(Long sessionId);

    /** 当前用户会话列表 */
    List<ConsultationReportVO> myReports();

    /** 结束在线咨询会话：基于症状字典推荐科室并归档 */
    ConsultationReportVO finishChatSession(Long sessionId);
}
