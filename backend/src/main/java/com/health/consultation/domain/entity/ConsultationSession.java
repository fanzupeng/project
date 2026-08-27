package com.health.consultation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 问诊会话：一次完整的前置问诊
 */
@Data
@TableName("consultation_session")
public class ConsultationSession {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 会话编号（业务可追溯） */
    private String sessionCode;

    private Long userId;

    /** 关联问卷模板（仅问卷流程使用，可空） */
    private Long templateId;

    /** 主诉描述 */
    private String symptomDesc;

    /** 问卷答案快照（JSON 字符串） */
    private String answersJson;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 最终推荐科室 ID（关联 department_dict.id） */
    private Long finalDeptId;

    /** 科室名快照 */
    private String deptName;

    /** 风险等级 低/中/高 */
    private String riskLevel;

    /** 问诊小结 / AI 报告 */
    private String summary;

    /** 报告状态 0未生成 1生成中 2完成 3失败 */
    private Integer reportStatus;

    /** 会话状态 1进行中 2已结束 3已取消 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
