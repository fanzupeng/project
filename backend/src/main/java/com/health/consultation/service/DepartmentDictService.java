package com.health.consultation.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.health.consultation.domain.entity.DepartmentDict;

import java.util.List;

/**
 * 科室字典服务
 */
public interface DepartmentDictService extends IService<DepartmentDict> {

    /** 启用中的科室列表（按排序） */
    List<DepartmentDict> listEnabled();

    /** 按名称模糊匹配科室 */
    DepartmentDict findByName(String deptName);
}
