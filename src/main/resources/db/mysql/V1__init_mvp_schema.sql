CREATE DATABASE IF NOT EXISTS socrates_study
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE socrates_study;

CREATE TABLE IF NOT EXISTS student
(
    id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学生主键',
    student_no      VARCHAR(32)     NOT NULL COMMENT '学生编号',
    student_name    VARCHAR(64)     NOT NULL COMMENT '学生姓名',
    grade_level     VARCHAR(32)     NOT NULL COMMENT '年级标识',
    physics_level   VARCHAR(32)     NOT NULL COMMENT '物理基础水平',
    account_status  VARCHAR(32)     NOT NULL COMMENT '账户状态',
    created_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted         TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_student_student_no (student_no),
    KEY idx_student_grade_level (grade_level),
    KEY idx_student_account_status (account_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='学生表';

CREATE TABLE IF NOT EXISTS knowledge_point
(
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '知识点主键',
    knowledge_code        VARCHAR(64)     NOT NULL COMMENT '知识点编码',
    subject_name          VARCHAR(32)     NOT NULL COMMENT '学科名称',
    module_name           VARCHAR(64)     NOT NULL COMMENT '模块名称',
    knowledge_name        VARCHAR(64)     NOT NULL COMMENT '知识点名称',
    knowledge_description VARCHAR(255)    DEFAULT NULL COMMENT '知识点说明',
    importance_level      VARCHAR(32)     NOT NULL COMMENT '重要程度',
    active_status         VARCHAR(32)     NOT NULL COMMENT '启用状态',
    created_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted               TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_knowledge_point_code (knowledge_code),
    KEY idx_knowledge_point_subject_module (subject_name, module_name),
    KEY idx_knowledge_point_active_status (active_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='知识点表';

CREATE TABLE IF NOT EXISTS knowledge_relation
(
    id                         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关系主键',
    source_knowledge_point_id  BIGINT UNSIGNED NOT NULL COMMENT '源知识点主键',
    target_knowledge_point_id  BIGINT UNSIGNED NOT NULL COMMENT '目标知识点主键',
    relation_type              VARCHAR(32)     NOT NULL COMMENT '关系类型',
    relation_description       VARCHAR(255)    DEFAULT NULL COMMENT '关系说明',
    created_time               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time               DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                    TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_knowledge_relation_unique (source_knowledge_point_id, target_knowledge_point_id, relation_type),
    KEY idx_knowledge_relation_source (source_knowledge_point_id),
    KEY idx_knowledge_relation_target (target_knowledge_point_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='知识点关系表';

CREATE TABLE IF NOT EXISTS study_session
(
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学习会话主键',
    session_no            VARCHAR(64)     NOT NULL COMMENT '学习会话编号',
    student_id            BIGINT UNSIGNED NOT NULL COMMENT '学生主键',
    subject_name          VARCHAR(32)     NOT NULL COMMENT '学科名称',
    module_name           VARCHAR(64)     NOT NULL COMMENT '模块名称',
    session_status        VARCHAR(32)     NOT NULL COMMENT '会话状态',
    current_stage         VARCHAR(32)     NOT NULL COMMENT '当前阶段',
    target_summary        VARCHAR(255)    DEFAULT NULL COMMENT '目标摘要',
    latest_summary        VARCHAR(255)    DEFAULT NULL COMMENT '最近总结',
    started_time          DATETIME        DEFAULT NULL COMMENT '开始时间',
    finished_time         DATETIME        DEFAULT NULL COMMENT '结束时间',
    created_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted               TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_study_session_no (session_no),
    KEY idx_study_session_student_status (student_id, session_status),
    KEY idx_study_session_stage (current_stage),
    KEY idx_study_session_created_time (created_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='学习会话表';

CREATE TABLE IF NOT EXISTS diagnosis_report
(
    id                           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '诊断报告主键',
    study_session_id             BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    student_id                   BIGINT UNSIGNED NOT NULL COMMENT '学生主键',
    diagnosis_status             VARCHAR(32)     NOT NULL COMMENT '诊断状态',
    misunderstanding_summary     VARCHAR(255)    DEFAULT NULL COMMENT '误区摘要',
    acceleration_issue_flag      TINYINT         NOT NULL DEFAULT 0 COMMENT '是否存在加速度误区',
    force_analysis_issue_flag    TINYINT         NOT NULL DEFAULT 0 COMMENT '是否存在受力分析误区',
    second_law_issue_flag        TINYINT         NOT NULL DEFAULT 0 COMMENT '是否存在牛顿第二定律误区',
    report_content               TEXT            DEFAULT NULL COMMENT '报告内容',
    created_time                 DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time                 DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                      TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_diagnosis_report_session (study_session_id),
    KEY idx_diagnosis_report_student (student_id),
    KEY idx_diagnosis_report_status (diagnosis_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='诊断报告表';

CREATE TABLE IF NOT EXISTS learning_plan
(
    id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '学习规划主键',
    study_session_id      BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    diagnosis_report_id   BIGINT UNSIGNED DEFAULT NULL COMMENT '诊断报告主键',
    plan_status           VARCHAR(32)     NOT NULL COMMENT '规划状态',
    plan_title            VARCHAR(128)    NOT NULL COMMENT '规划标题',
    plan_goal             VARCHAR(255)    DEFAULT NULL COMMENT '规划目标',
    recommended_steps     TEXT            DEFAULT NULL COMMENT '建议步骤',
    focus_knowledge_codes VARCHAR(255)    DEFAULT NULL COMMENT '重点知识点编码列表',
    created_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted               TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_learning_plan_session (study_session_id),
    KEY idx_learning_plan_diagnosis (diagnosis_report_id),
    KEY idx_learning_plan_status (plan_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='学习规划表';

CREATE TABLE IF NOT EXISTS diagnosis_report_knowledge_point
(
    id                        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '诊断知识点关联主键',
    diagnosis_report_id       BIGINT UNSIGNED NOT NULL COMMENT '诊断报告主键',
    knowledge_point_id        BIGINT UNSIGNED NOT NULL COMMENT '知识点主键',
    issue_type                VARCHAR(32)     NOT NULL COMMENT '问题类型',
    mastery_level             VARCHAR(32)     NOT NULL COMMENT '掌握程度',
    issue_summary             VARCHAR(255)    DEFAULT NULL COMMENT '问题摘要',
    created_time              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                   TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_diagnosis_report_knowledge_point (diagnosis_report_id, knowledge_point_id, issue_type),
    KEY idx_diagnosis_rkp_report (diagnosis_report_id),
    KEY idx_diagnosis_rkp_knowledge_point (knowledge_point_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='诊断报告知识点关联表';

CREATE TABLE IF NOT EXISTS discussion_turn
(
    id                       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '讨论轮次主键',
    study_session_id         BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    learning_plan_id         BIGINT UNSIGNED DEFAULT NULL COMMENT '学习规划主键',
    turn_no                  INT             NOT NULL COMMENT '轮次编号',
    speaker_role             VARCHAR(32)     NOT NULL COMMENT '发言角色',
    stage_code               VARCHAR(32)     NOT NULL COMMENT '阶段编码',
    question_text            TEXT            DEFAULT NULL COMMENT '问题内容',
    answer_text              TEXT            DEFAULT NULL COMMENT '回答内容',
    turn_summary             VARCHAR(255)    DEFAULT NULL COMMENT '轮次总结',
    created_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                  TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_discussion_turn_session_turn_no (study_session_id, turn_no),
    KEY idx_discussion_turn_plan (learning_plan_id),
    KEY idx_discussion_turn_speaker_role (speaker_role),
    KEY idx_discussion_turn_stage_code (stage_code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='讨论轮次表';

CREATE TABLE IF NOT EXISTS resource_bundle
(
    id                      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '资源包主键',
    study_session_id        BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    discussion_turn_id      BIGINT UNSIGNED DEFAULT NULL COMMENT '讨论轮次主键',
    learning_plan_id        BIGINT UNSIGNED DEFAULT NULL COMMENT '学习规划主键',
    resource_status         VARCHAR(32)     NOT NULL COMMENT '资源状态',
    bundle_title            VARCHAR(128)    NOT NULL COMMENT '资源包标题',
    bundle_type             VARCHAR(32)     NOT NULL COMMENT '资源包类型',
    bundle_summary          VARCHAR(255)    DEFAULT NULL COMMENT '资源包摘要',
    content_snapshot        TEXT            DEFAULT NULL COMMENT '内容快照',
    created_time            DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time            DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                 TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_resource_bundle_session (study_session_id),
    KEY idx_resource_bundle_turn (discussion_turn_id),
    KEY idx_resource_bundle_plan (learning_plan_id),
    KEY idx_resource_bundle_status (resource_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='资源包表';

CREATE TABLE IF NOT EXISTS exercise_item
(
    id                       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习题主键',
    resource_bundle_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '资源包主键',
    primary_knowledge_point_id BIGINT UNSIGNED DEFAULT NULL COMMENT '主知识点主键',
    item_type                VARCHAR(32)     NOT NULL COMMENT '题目类型',
    difficulty_level         VARCHAR(32)     NOT NULL COMMENT '难度等级',
    stem_text                TEXT            NOT NULL COMMENT '题干内容',
    reference_answer         TEXT            DEFAULT NULL COMMENT '参考答案',
    analysis_content         TEXT            DEFAULT NULL COMMENT '解析内容',
    item_status              VARCHAR(32)     NOT NULL COMMENT '题目状态',
    created_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                  TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_exercise_item_resource_bundle (resource_bundle_id),
    KEY idx_exercise_item_knowledge_point (primary_knowledge_point_id),
    KEY idx_exercise_item_status (item_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='练习题表';

CREATE TABLE IF NOT EXISTS exercise_record
(
    id                       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '练习记录主键',
    study_session_id         BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    exercise_item_id         BIGINT UNSIGNED NOT NULL COMMENT '练习题主键',
    resource_bundle_id       BIGINT UNSIGNED DEFAULT NULL COMMENT '资源包主键',
    student_id               BIGINT UNSIGNED NOT NULL COMMENT '学生主键',
    record_status            VARCHAR(32)     NOT NULL COMMENT '记录状态',
    answer_result            VARCHAR(32)     NOT NULL COMMENT '作答结果',
    student_answer           TEXT            DEFAULT NULL COMMENT '学生作答',
    answer_duration_seconds  INT             DEFAULT NULL COMMENT '作答耗时秒数',
    linked_knowledge_code    VARCHAR(64)     DEFAULT NULL COMMENT '关联知识点编码',
    created_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time             DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                  TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_exercise_record_session (study_session_id),
    KEY idx_exercise_record_item (exercise_item_id),
    KEY idx_exercise_record_student (student_id),
    KEY idx_exercise_record_result (answer_result)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='练习记录表';

CREATE TABLE IF NOT EXISTS reflection_report
(
    id                        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '反思报告主键',
    study_session_id          BIGINT UNSIGNED NOT NULL COMMENT '学习会话主键',
    learning_plan_id          BIGINT UNSIGNED DEFAULT NULL COMMENT '学习规划主键',
    reflection_status         VARCHAR(32)     NOT NULL COMMENT '反思状态',
    mastery_summary           VARCHAR(255)    DEFAULT NULL COMMENT '掌握情况摘要',
    remaining_issue_summary   VARCHAR(255)    DEFAULT NULL COMMENT '剩余问题摘要',
    next_action_summary       VARCHAR(255)    DEFAULT NULL COMMENT '下一步建议摘要',
    reflection_content        TEXT            DEFAULT NULL COMMENT '反思内容',
    created_time              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time              DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted                   TINYINT         NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    KEY idx_reflection_report_session (study_session_id),
    KEY idx_reflection_report_plan (learning_plan_id),
    KEY idx_reflection_report_status (reflection_status)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='反思报告表';
