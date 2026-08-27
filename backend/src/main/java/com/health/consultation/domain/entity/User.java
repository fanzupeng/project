package com.health.consultation.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户
 */
@Data
@TableName("sys_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** 密码仅入库与校验使用，序列化时忽略 */
    @JsonIgnore
    private String password;

    private String nickname;

    /** 真实姓名（医疗档案用，可选） */
    private String realName;

    /** 0-未知 1-男 2-女 */
    private Integer gender;

    private java.time.LocalDate birthDate;

    private String phone;

    private String avatar;

    /** 0-普通用户 1-管理员 */
    private Integer role;

    /** 0-禁用 1-正常 */
    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    @TableLogic
    @JsonIgnore
    private Integer deleted;
}
