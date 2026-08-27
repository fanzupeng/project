package com.health.consultation.domain.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 问诊会话 / 报告 VO
 */
@Data
public class ConsultationReportVO {

    private Long id;

    private String sessionCode;

    /** 会话状态 1进行中 2已结束 3已取消 */
    private Integer status;

    /** 报告状态 0未生成 1生成中 2完成 3失败 */
    private Integer reportStatus;

    private String symptomDesc;

    /** 推荐科室名快照 */
    private String deptName;

    private String riskLevel;

    private String summary;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    /** 完整对话记录 */
    private List<ChatMessageVO> messages;
}
