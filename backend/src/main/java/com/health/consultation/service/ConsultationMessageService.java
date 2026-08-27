package com.health.consultation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.health.consultation.domain.entity.ConsultationMessage;

import java.util.List;

/**
 * 问诊消息服务
 */
public interface ConsultationMessageService extends IService<ConsultationMessage> {

    /** 某会话全部消息（按时间正序） */
    List<ConsultationMessage> listBySession(Long sessionId);
}
