package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 学习规划实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("learning_plan")
public class LearningPlanEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 诊断报告主键。
     */
    @Column("diagnosis_report_id")
    private Long diagnosisReportId;

    /**
     * 规划状态。
     */
    @Column("plan_status")
    private String planStatus;

    /**
     * 规划标题。
     */
    @Column("plan_title")
    private String planTitle;

    /**
     * 规划目标。
     */
    @Column("plan_goal")
    private String planGoal;

    /**
     * 建议步骤。
     */
    @Column("recommended_steps")
    private String recommendedSteps;

    /**
     * 重点知识点编码列表。
     */
    @Column("focus_knowledge_codes")
    private String focusKnowledgeCodes;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getDiagnosisReportId() {
        return diagnosisReportId;
    }

    public void setDiagnosisReportId(Long diagnosisReportId) {
        this.diagnosisReportId = diagnosisReportId;
    }

    public String getPlanStatus() {
        return planStatus;
    }

    public void setPlanStatus(String planStatus) {
        this.planStatus = planStatus;
    }

    public String getPlanTitle() {
        return planTitle;
    }

    public void setPlanTitle(String planTitle) {
        this.planTitle = planTitle;
    }

    public String getPlanGoal() {
        return planGoal;
    }

    public void setPlanGoal(String planGoal) {
        this.planGoal = planGoal;
    }

    public String getRecommendedSteps() {
        return recommendedSteps;
    }

    public void setRecommendedSteps(String recommendedSteps) {
        this.recommendedSteps = recommendedSteps;
    }

    public String getFocusKnowledgeCodes() {
        return focusKnowledgeCodes;
    }

    public void setFocusKnowledgeCodes(String focusKnowledgeCodes) {
        this.focusKnowledgeCodes = focusKnowledgeCodes;
    }
}
