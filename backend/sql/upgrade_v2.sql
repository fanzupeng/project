-- =====================================================================
-- v1 → v2 升级脚本（已在运行 v1 的库使用）
-- 1. sys_user 补充医疗规范字段
-- 2. 新增 问诊会话 / 问诊消息 / 科室字典 / 症状字典 四张表
-- 3. 历史 consultation_record 数据迁移进 consultation_session 后弃用
-- 用法：mysql -uroot -p health_consultation < upgrade_v2.sql
-- =====================================================================

-- 1. 用户表补充字段 ---------------------------------------------------
ALTER TABLE sys_user
    ADD COLUMN real_name  VARCHAR(32) DEFAULT NULL COMMENT '真实姓名' AFTER nickname,
    ADD COLUMN gender     TINYINT     NOT NULL DEFAULT 0 COMMENT '0-未知 1-男 2-女' AFTER real_name,
    ADD COLUMN birth_date DATE        DEFAULT NULL COMMENT '出生日期' AFTER gender;
ALTER TABLE sys_user ADD KEY idx_phone (phone);

-- 2. 新增四张表 ---------------------------------------------------------
CREATE TABLE IF NOT EXISTS consultation_session (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    session_code  VARCHAR(32)     NOT NULL,
    user_id       BIGINT UNSIGNED NOT NULL,
    template_id   BIGINT UNSIGNED DEFAULT NULL,
    symptom_desc  VARCHAR(500)    DEFAULT NULL,
    answers_json  JSON            DEFAULT NULL,
    start_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time      DATETIME        DEFAULT NULL,
    final_dept_id BIGINT UNSIGNED DEFAULT NULL,
    dept_name     VARCHAR(64)     DEFAULT NULL,
    risk_level    VARCHAR(16)     DEFAULT NULL,
    summary       TEXT            DEFAULT NULL,
    report_status TINYINT         NOT NULL DEFAULT 0,
    status        TINYINT         NOT NULL DEFAULT 1,
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_session_code (session_code),
    KEY idx_user_start (user_id, start_time),
    KEY idx_status (status)
) ENGINE = InnoDB COMMENT ='问诊会话表';

CREATE TABLE IF NOT EXISTS consultation_message (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    session_id  BIGINT UNSIGNED NOT NULL,
    role        VARCHAR(16) NOT NULL,
    content     TEXT        NOT NULL,
    token_count INT         DEFAULT NULL,
    msg_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT     NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_session_time (session_id, msg_time),
    KEY idx_session_role (session_id, role)
) ENGINE = InnoDB COMMENT ='问诊消息表';

CREATE TABLE IF NOT EXISTS department_dict (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    dept_code     VARCHAR(32) NOT NULL,
    dept_name     VARCHAR(64) NOT NULL,
    dept_desc     VARCHAR(500) DEFAULT NULL,
    symptom_range VARCHAR(500) DEFAULT NULL,
    sort          INT     NOT NULL DEFAULT 0,
    status        TINYINT NOT NULL DEFAULT 1,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_dept_code (dept_code),
    KEY idx_dept_name (dept_name)
) ENGINE = InnoDB COMMENT ='科室字典表';

CREATE TABLE IF NOT EXISTS symptom_dict (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    symptom_code  VARCHAR(32) NOT NULL,
    symptom_name  VARCHAR(64) NOT NULL,
    common_causes VARCHAR(500) DEFAULT NULL,
    dept_id       BIGINT UNSIGNED DEFAULT NULL,
    keyword       VARCHAR(255) DEFAULT NULL,
    sort          INT     NOT NULL DEFAULT 0,
    status        TINYINT NOT NULL DEFAULT 1,
    create_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_symptom_code (symptom_code),
    KEY idx_dept_id (dept_id),
    KEY idx_symptom_name (symptom_name)
) ENGINE = InnoDB COMMENT ='症状字典表';

-- 3. 历史数据迁移（可选，确认无误后执行） --------------------------------
-- INSERT INTO consultation_session (session_code, user_id, symptom_desc, start_time, end_time,
--                                   dept_name, risk_level, summary, report_status, status, create_time, update_time, deleted)
-- SELECT CONCAT('LEGACY', id), user_id, symptom_desc, create_time, update_time,
--        dept_suggestion, risk_level, report_content,
--        CASE status WHEN 2 THEN 2 WHEN 3 THEN 3 ELSE 1 END,
--        CASE status WHEN 2 THEN 2 WHEN 3 THEN 3 ELSE 1 END,
--        create_time, update_time, deleted
-- FROM consultation_record;

-- 确认迁移完成后弃用旧表：
-- DROP TABLE consultation_record;
