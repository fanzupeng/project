-- =====================================================================
-- 冒烟测试用 H2 兼容 Schema（MySQL 模式），镜像 init.sql 的 v2 表结构
-- =====================================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(32)  NOT NULL,
    password    VARCHAR(128) NOT NULL,
    nickname    VARCHAR(32),
    real_name   VARCHAR(32),
    gender      TINYINT NOT NULL DEFAULT 0,
    birth_date  DATE,
    phone       VARCHAR(20),
    avatar      VARCHAR(255),
    role        TINYINT NOT NULL DEFAULT 0,
    status      TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_username UNIQUE (username)
);

CREATE TABLE IF NOT EXISTS consultation_session (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_code  VARCHAR(32) NOT NULL,
    user_id       BIGINT NOT NULL,
    template_id   BIGINT,
    symptom_desc  VARCHAR(500),
    answers_json  CLOB,
    start_time    DATETIME DEFAULT CURRENT_TIMESTAMP,
    end_time      DATETIME,
    final_dept_id BIGINT,
    dept_name     VARCHAR(64),
    risk_level    VARCHAR(16),
    summary       CLOB,
    report_status TINYINT NOT NULL DEFAULT 0,
    status        TINYINT NOT NULL DEFAULT 1,
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_session_code UNIQUE (session_code)
);

CREATE TABLE IF NOT EXISTS consultation_message (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id  BIGINT NOT NULL,
    role        VARCHAR(16) NOT NULL,
    content     CLOB NOT NULL,
    token_count INT,
    msg_time    DATETIME DEFAULT CURRENT_TIMESTAMP,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS department_dict (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    dept_code     VARCHAR(32) NOT NULL,
    dept_name     VARCHAR(64) NOT NULL,
    dept_desc     VARCHAR(500),
    symptom_range VARCHAR(500),
    sort          INT NOT NULL DEFAULT 0,
    status        TINYINT NOT NULL DEFAULT 1,
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_dept_code UNIQUE (dept_code)
);

CREATE TABLE IF NOT EXISTS symptom_dict (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    symptom_code  VARCHAR(32) NOT NULL,
    symptom_name  VARCHAR(64) NOT NULL,
    common_causes VARCHAR(500),
    dept_id       BIGINT,
    keyword       VARCHAR(255),
    sort          INT NOT NULL DEFAULT 0,
    status        TINYINT NOT NULL DEFAULT 1,
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0,
    CONSTRAINT uk_symptom_code UNIQUE (symptom_code)
);

CREATE TABLE IF NOT EXISTS qa_template (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(64) NOT NULL,
    description VARCHAR(255),
    status      TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted     TINYINT NOT NULL DEFAULT 0
);

CREATE TABLE IF NOT EXISTS qa_question (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_id   BIGINT NOT NULL,
    question_text VARCHAR(255) NOT NULL,
    question_type VARCHAR(16)  NOT NULL,
    options       CLOB,
    required      TINYINT NOT NULL DEFAULT 1,
    sort          INT     NOT NULL DEFAULT 0,
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    deleted       TINYINT NOT NULL DEFAULT 0
);
