package com.health.consultation.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.SymptomDict;
import com.health.consultation.mapper.SymptomDictMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 症状字典服务实现（读走缓存，写后失效）
 */
@Service
@RequiredArgsConstructor
public class SymptomDictServiceImpl extends ServiceImpl<SymptomDictMapper, SymptomDict>
        implements SymptomDictService {

    private final DepartmentDictService departmentDictService;
    private final DictCacheService dictCacheService;

    @Override
    public List<SymptomDict> listEnabled() {
        return dictCacheService.getEnabledSymptoms();
    }

    @Override
    public DepartmentDict matchDept(String text) {
        if (!StringUtils.hasText(text)) {
            return null;
        }
        String lower = text.toLowerCase();
        // deptId -> 命中次数
        Map<Long, Integer> scores = new HashMap<>();
        for (SymptomDict symptom : listEnabled()) {
            boolean hit = false;
            if (StringUtils.hasText(symptom.getSymptomName()) && lower.contains(symptom.getSymptomName().toLowerCase())) {
                hit = true;
            }
            if (!hit && StringUtils.hasText(symptom.getKeyword())) {
                for (String kw : symptom.getKeyword().split("[\\s,，;；]+")) {
                    if (StringUtils.hasText(kw) && lower.contains(kw.toLowerCase())) {
                        hit = true;
                        break;
                    }
                }
            }
            if (hit && symptom.getDeptId() != null) {
                scores.merge(symptom.getDeptId(), 1, Integer::sum);
            }
        }
        if (scores.isEmpty()) {
            return null;
        }
        Long topDeptId = scores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
        return topDeptId == null ? null : departmentDictService.getById(topDeptId);
    }

    @Override
    public boolean updateById(SymptomDict entity) {
        boolean updated = super.updateById(entity);
        dictCacheService.evictSymptoms();
        return updated;
    }

    @Override
    public boolean removeById(java.io.Serializable id) {
        boolean removed = super.removeById(id);
        dictCacheService.evictSymptoms();
        return removed;
    }
}
