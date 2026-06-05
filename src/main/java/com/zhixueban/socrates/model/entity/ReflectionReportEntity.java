package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 反思报告实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("reflection_report")
public class ReflectionReportEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 学习规划主键。
     */
    @Column("learning_plan_id")
    private Long learningPlanId;

    /**
     * 反思状态。
     */
    @Column("reflection_status")
    private String reflectionStatus;

    /**
     * 掌握情况摘要。
     */
    @Column("mastery_summary")
    private String masterySummary;

    /**
     * 剩余问题摘要。
     */
    @Column("remaining_issue_summary")
    private String remainingIssueSummary;

    /**
     * 下一步建议摘要。
     */
    @Column("next_action_summary")
    private String nextActionSummary;

    /**
     * 反思内容。
     */
    @Column("reflection_content")
    private String reflectionContent;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getLearningPlanId() {
        return learningPlanId;
    }

    public void setLearningPlanId(Long learningPlanId) {
        this.learningPlanId = learningPlanId;
    }

    public String getReflectionStatus() {
        return reflectionStatus;
    }

    public void setReflectionStatus(String reflectionStatus) {
        this.reflectionStatus = reflectionStatus;
    }

    public String getMasterySummary() {
        return masterySummary;
    }

    public void setMasterySummary(String masterySummary) {
        this.masterySummary = masterySummary;
    }

    public String getRemainingIssueSummary() {
        return remainingIssueSummary;
    }

    public void setRemainingIssueSummary(String remainingIssueSummary) {
        this.remainingIssueSummary = remainingIssueSummary;
    }

    public String getNextActionSummary() {
        return nextActionSummary;
    }

    public void setNextActionSummary(String nextActionSummary) {
        this.nextActionSummary = nextActionSummary;
    }

    public String getReflectionContent() {
        return reflectionContent;
    }

    public void setReflectionContent(String reflectionContent) {
        this.reflectionContent = reflectionContent;
    }
}
