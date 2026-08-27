package com.health.consultation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.health.consultation.common.constant.RedisConstants;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.SymptomDict;
import com.health.consultation.mapper.DepartmentDictMapper;
import com.health.consultation.mapper.SymptomDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 基础字典缓存访问层：
 * 独立于业务服务，避免类内自调用绕过 Spring Cache 代理（self-invocation 问题）。
 * 写操作后通过 evict 方法失效缓存，保证缓存与数据库一致性（Cache-Aside + 写失效）。
 */
@Service
@RequiredArgsConstructor
public class DictCacheService {

    private final DepartmentDictMapper departmentDictMapper;
    private final SymptomDictMapper symptomDictMapper;

    @Cacheable(cacheNames = RedisConstants.CACHE_DEPT_ENABLED)
    public List<DepartmentDict> getEnabledDepartments() {
        return departmentDictMapper.selectList(new LambdaQueryWrapper<DepartmentDict>()
                .eq(DepartmentDict::getStatus, 1)
                .orderByAsc(DepartmentDict::getSort));
    }

    @Cacheable(cacheNames = RedisConstants.CACHE_SYMPTOM_ENABLED)
    public List<SymptomDict> getEnabledSymptoms() {
        return symptomDictMapper.selectList(new LambdaQueryWrapper<SymptomDict>()
                .eq(SymptomDict::getStatus, 1)
                .orderByAsc(SymptomDict::getSort));
    }

    @CacheEvict(cacheNames = RedisConstants.CACHE_DEPT_ENABLED, allEntries = true)
    public void evictDepartments() {
        // 方法体为空：仅触发缓存失效
    }

    @CacheEvict(cacheNames = RedisConstants.CACHE_SYMPTOM_ENABLED, allEntries = true)
    public void evictSymptoms() {
        // 方法体为空：仅触发缓存失效
    }
}
