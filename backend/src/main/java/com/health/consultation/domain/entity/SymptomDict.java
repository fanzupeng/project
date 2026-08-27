package com.health.consultation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 症状字典
 */
@Data
@TableName("symptom_dict")
public class SymptomDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String symptomCode;

    private String symptomName;

    /** 常见病因 */
    private String commonCauses;

    /** 关联科室 ID（department_dict.id） */
    private Long deptId;

    /** 检索关键词（空格分隔） */
    private String keyword;

    private Integer sort;

    /** 0-停用 1-启用 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
