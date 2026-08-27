package com.health.consultation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.SymptomDict;

import java.util.List;

/**
 * 症状字典服务
 */
public interface SymptomDictService extends IService<SymptomDict> {

    /** 启用中的症状列表 */
    List<SymptomDict> listEnabled();

    /**
     * 症状文本 → 推荐科室（基于症状名/关键词命中计分，命中最高科室优先）
     */
    DepartmentDict matchDept(String text);
}
