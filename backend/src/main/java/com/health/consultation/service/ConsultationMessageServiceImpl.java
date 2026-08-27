package com.health.consultation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.health.consultation.domain.entity.ConsultationMessage;
import com.health.consultation.mapper.ConsultationMessageMapper;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 问诊消息服务实现
 */
@Service
public class ConsultationMessageServiceImpl extends ServiceImpl<ConsultationMessageMapper, ConsultationMessage>
        implements ConsultationMessageService {

    @Override
    public List<ConsultationMessage> listBySession(Long sessionId) {
        return list(new LambdaQueryWrapper<ConsultationMessage>()
                .eq(ConsultationMessage::getSessionId, sessionId)
                .orderByAsc(ConsultationMessage::getMsgTime));
    }
}
