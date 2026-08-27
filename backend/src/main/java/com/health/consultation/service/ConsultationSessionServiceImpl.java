package com.health.consultation.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.health.consultation.common.constant.RedisConstants;
import com.health.consultation.domain.entity.ConsultationSession;
import com.health.consultation.mapper.ConsultationSessionMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * 问诊会话服务实现（基础 CRUD 由 MyBatis-Plus IService 提供）
 * 会话读取走缓存，写入后失效，减少高频对话场景下的数据库查询。
 */
@Service
public class ConsultationSessionServiceImpl extends ServiceImpl<ConsultationSessionMapper, ConsultationSession>
        implements ConsultationSessionService {

    @Override
    @Cacheable(cacheNames = RedisConstants.CACHE_SESSION, key = "#id")
    public ConsultationSession getById(java.io.Serializable id) {
        return super.getById(id);
    }

    @Override
    @CacheEvict(cacheNames = RedisConstants.CACHE_SESSION, key = "#entity.getId()")
    public boolean updateById(ConsultationSession entity) {
        return super.updateById(entity);
    }

    @Override
    @CacheEvict(cacheNames = RedisConstants.CACHE_SESSION, key = "#id")
    public boolean removeById(java.io.Serializable id) {
        return super.removeById(id);
    }
}
