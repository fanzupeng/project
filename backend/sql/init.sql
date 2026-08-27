-- =====================================================================
-- 智能健康咨询平台 - 数据库初始化脚本（v2）
-- 适用：MySQL 8.0 | 用法：mysql -uroot -p < init.sql
-- 说明：
--   * 已安装 v1 的库请改用 sql/upgrade_v2.sql 迁移
--   * 种子数据（admin / 问卷 / 科室与症状字典）由后端 DataInitializer 写入
-- =====================================================================

CREATE DATABASE IF NOT EXISTS health_consultation
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE health_consultation;

-- ---------------------------------------------------------------------
-- 1. 用户表（基础信息 + 登录凭证）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(32)     NOT NULL                COMMENT '用户名',
    password    VARCHAR(128)    NOT NULL                COMMENT 'BCrypt 密码',
    nickname    VARCHAR(32)     DEFAULT NULL            COMMENT '昵称',
    real_name   VARCHAR(32)     DEFAULT NULL            COMMENT '真实姓名',
    gender      TINYINT         NOT NULL DEFAULT 0      COMMENT '0-未知 1-男 2-女',
    birth_date  DATE            DEFAULT NULL            COMMENT '出生日期',
    phone       VARCHAR(20)     DEFAULT NULL            COMMENT '手机号',
    avatar      VARCHAR(255)    DEFAULT NULL            COMMENT '头像',
    role        TINYINT         NOT NULL DEFAULT 0      COMMENT '0-普通用户 1-管理员',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '0-禁用 1-正常',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT         NOT NULL DEFAULT 0      COMMENT '0-未删除 1-已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    KEY idx_phone (phone)
) ENGINE = InnoDB COMMENT ='用户表';

-- ---------------------------------------------------------------------
-- 2. 问诊会话表（一次完整的前置问诊）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consultation_session (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    session_code  VARCHAR(32)     NOT NULL                COMMENT '会话编号（业务可追溯）',
    user_id       BIGINT UNSIGNED NOT NULL                COMMENT '用户 ID',
    template_id   BIGINT UNSIGNED DEFAULT NULL            COMMENT '关联问卷模板（问卷流程）',
    symptom_desc  VARCHAR(500)    DEFAULT NULL            COMMENT '主诉描述',
    answers_json  JSON            DEFAULT NULL            COMMENT '问卷答案快照',
    start_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
    end_time      DATETIME        DEFAULT NULL            COMMENT '结束时间',
    final_dept_id BIGINT UNSIGNED DEFAULT NULL            COMMENT '最终推荐科室 ID',
    dept_name     VARCHAR(64)     DEFAULT NULL            COMMENT '科室名快照',
    risk_level    VARCHAR(16)     DEFAULT NULL            COMMENT '风险等级 低/中/高',
    summary       TEXT            DEFAULT NULL            COMMENT '问诊小结/AI 报告',
    report_status TINYINT         NOT NULL DEFAULT 0      COMMENT '报告状态 0未生成 1生成中 2完成 3失败',
    status        TINYINT         NOT NULL DEFAULT 1      COMMENT '会话状态 1进行中 2已结束 3已取消',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_session_code (session_code),
    KEY idx_user_start (user_id, start_time),
    KEY idx_status (status)
) ENGINE = InnoDB COMMENT ='问诊会话表';

-- ---------------------------------------------------------------------
-- 3. 问诊消息表（用户/AI 对话记录，持久化用于医疗留痕）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS consultation_message (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    session_id  BIGINT UNSIGNED NOT NULL                COMMENT '会话 ID',
    role        VARCHAR(16)     NOT NULL                COMMENT '角色 USER/AI',
    content     TEXT            NOT NULL                COMMENT '消息内容',
    token_count INT             DEFAULT NULL            COMMENT 'LLM token 用量',
    msg_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '消息时间戳',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_session_time (session_id, msg_time),
    KEY idx_session_role (session_id, role)
) ENGINE = InnoDB COMMENT ='问诊消息表';

-- ---------------------------------------------------------------------
-- 4. 科室字典表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS department_dict (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    dept_code     VARCHAR(32)     NOT NULL                COMMENT '科室编码',
    dept_name     VARCHAR(64)     NOT NULL                COMMENT '科室名称',
    dept_desc     VARCHAR(500)    DEFAULT NULL            COMMENT '科室描述',
    symptom_range VARCHAR(500)    DEFAULT NULL            COMMENT '对应症状范围',
    sort          INT             NOT NULL DEFAULT 0      COMMENT '排序',
    status        TINYINT         NOT NULL DEFAULT 1      COMMENT '0-停用 1-启用',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_code (dept_code),
    KEY idx_dept_name (dept_name)
) ENGINE = InnoDB COMMENT ='科室字典表';

-- ---------------------------------------------------------------------
-- 5. 症状字典表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS symptom_dict (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    symptom_code  VARCHAR(32)     NOT NULL                COMMENT '症状编码',
    symptom_name  VARCHAR(64)     NOT NULL                COMMENT '症状名称',
    common_causes VARCHAR(500)    DEFAULT NULL            COMMENT '常见病因',
    dept_id       BIGINT UNSIGNED DEFAULT NULL            COMMENT '关联科室 ID',
    keyword       VARCHAR(255)    DEFAULT NULL            COMMENT '检索关键词（空格分隔）',
    sort          INT             NOT NULL DEFAULT 0      COMMENT '排序',
    status        TINYINT         NOT NULL DEFAULT 1      COMMENT '0-停用 1-启用',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_symptom_code (symptom_code),
    KEY idx_dept_id (dept_id),
    KEY idx_symptom_name (symptom_name)
) ENGINE = InnoDB COMMENT ='症状字典表';

-- ---------------------------------------------------------------------
-- 6. 问诊问卷模板（v1 功能保留：标准化症状采集）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS qa_template (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(64)     NOT NULL                COMMENT '模板名称',
    description VARCHAR(255)    DEFAULT NULL            COMMENT '模板说明',
    status      TINYINT         NOT NULL DEFAULT 1      COMMENT '0-停用 1-启用',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT ='问诊问卷模板表';

CREATE TABLE IF NOT EXISTS qa_question (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    template_id   BIGINT UNSIGNED NOT NULL                COMMENT '所属模板',
    question_text VARCHAR(255)    NOT NULL                COMMENT '题目内容',
    question_type VARCHAR(16)     NOT NULL                COMMENT 'RADIO/CHECKBOX/SCALE/TEXTAREA',
    options       JSON            DEFAULT NULL            COMMENT '选项 JSON 数组',
    required      TINYINT         NOT NULL DEFAULT 1      COMMENT '1-必答 0-选答',
    sort          INT             NOT NULL DEFAULT 0      COMMENT '排序',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_template (template_id)
) ENGINE = InnoDB COMMENT ='问卷题目表';
