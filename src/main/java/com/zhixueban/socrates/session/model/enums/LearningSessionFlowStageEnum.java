package com.zhixueban.socrates.session.model.enums;

/**
 * 学习会话主流程阶段枚举。
 *
 * @author Codex
 * @since 0.0.1
 */
public enum LearningSessionFlowStageEnum {

    /**
     * 已创建。
     */
    CREATED,

    /**
     * 诊断中。
     */
    DIAGNOSING,

    /**
     * 已诊断。
     */
    DIAGNOSED,

    /**
     * 规划中。
     */
    PLANNING,

    /**
     * 已规划。
     */
    PLANNED,

    /**
     * 讨论中。
     */
    DISCUSSING,

    /**
     * 已讨论。
     */
    DISCUSSED,

    /**
     * 练习中。
     */
    PRACTICING,

    /**
     * 已完成。
     */
    COMPLETED
}
