package com.health.consultation.controller;

import com.health.consultation.common.Result;
import com.health.consultation.domain.entity.DepartmentDict;
import com.health.consultation.domain.entity.SymptomDict;
import com.health.consultation.service.DepartmentDictService;
import com.health.consultation.service.SymptomDictService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 科室 / 症状字典接口
 */
@RestController
@RequestMapping("/api/dict")
@RequiredArgsConstructor
public class DictController {

    private final DepartmentDictService departmentDictService;
    private final SymptomDictService symptomDictService;

    @GetMapping("/departments")
    public Result<List<DepartmentDict>> departments() {
        return Result.success(departmentDictService.listEnabled());
    }

    @GetMapping("/symptoms")
    public Result<List<SymptomDict>> symptoms() {
        return Result.success(symptomDictService.listEnabled());
    }
}
