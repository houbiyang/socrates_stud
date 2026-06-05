package com.zhixueban.socrates.session.model.dto;

/**
 * 学习会话创建请求骨架。
 *
 * <p>本轮仅保留结构占位，不承载真实参数约束。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionCreateRequest {

    /**
     * 学生编号。
     */
    private Long studentId;

    /**
     * 目标摘要。
     */
    private String targetSummary;

    /**
     * 获取学生编号。
     *
     * @return 学生编号
     */
    public Long getStudentId() {
        return studentId;
    }

    /**
     * 设置学生编号。
     *
     * @param studentId 学生编号
     */
    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    /**
     * 获取目标摘要。
     *
     * @return 目标摘要
     */
    public String getTargetSummary() {
        return targetSummary;
    }

    /**
     * 设置目标摘要。
     *
     * @param targetSummary 目标摘要
     */
    public void setTargetSummary(String targetSummary) {
        this.targetSummary = targetSummary;
    }
}
