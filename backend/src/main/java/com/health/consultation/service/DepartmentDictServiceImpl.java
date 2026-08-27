package com.health.consultation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.mapper.DepartmentDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 科室字典服务实现（读走缓存，写后失效）
 */
@Service
@RequiredArgsConstructor
public class DepartmentDictServiceImpl extends ServiceImpl<DepartmentDictMapper, DepartmentDict>
        implements DepartmentDictService {

    private final DictCacheService dictCacheService;

    @Override
    public List<DepartmentDict> listEnabled() {
        return dictCacheService.getEnabledDepartments();
    }

    @Override
    public DepartmentDict findByName(String deptName) {
        if (!StringUtils.hasText(deptName)) {
            return null;
        }
        return list(new LambdaQueryWrapper<DepartmentDict>()
                        .eq(DepartmentDict::getStatus, 1)
                        .like(DepartmentDict::getDeptName, deptName.trim())
                        .last("LIMIT 1"))
                .stream().findFirst().orElse(null);
    }

    @Override
    public boolean updateById(DepartmentDict entity) {
        boolean updated = super.updateById(entity);
        dictCacheService.evictDepartments();
        return updated;
    }

    @Override
    public boolean removeById(java.io.Serializable id) {
        boolean removed = super.removeById(id);
        dictCacheService.evictDepartments();
        return removed;
    }
}
