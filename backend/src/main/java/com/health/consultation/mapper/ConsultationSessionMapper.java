package com.health.consultation.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.health.consultation.domain.entity.ConsultationSession;
import org.apache.ibatis.annotations.Param;

/**
 * 问诊会话 Mapper
 */
public interface ConsultationSessionMapper extends BaseMapper<ConsultationSession> {

    /** 按用户分页查询会话（倒序，含科室名快照等完整列） */
    IPage<ConsultationSession> selectPageByUser(Page<ConsultationSession> page, @Param("userId") Long userId);
}
