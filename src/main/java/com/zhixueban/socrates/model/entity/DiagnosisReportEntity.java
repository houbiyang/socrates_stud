package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 诊断报告实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("diagnosis_report")
public class DiagnosisReportEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 学生主键。
     */
    @Column("student_id")
    private Long studentId;

    /**
     * 诊断状态。
     */
    @Column("diagnosis_status")
    private String diagnosisStatus;

    /**
     * 误区摘要。
     */
    @Column("misunderstanding_summary")
    private String misunderstandingSummary;

    /**
     * 加速度误区标记。
     */
    @Column("acceleration_issue_flag")
    private Integer accelerationIssueFlag;

    /**
     * 受力分析误区标记。
     */
    @Column("force_analysis_issue_flag")
    private Integer forceAnalysisIssueFlag;

    /**
     * 牛顿第二定律误区标记。
     */
    @Column("second_law_issue_flag")
    private Integer secondLawIssueFlag;

    /**
     * 报告内容。
     */
    @Column("report_content")
    private String reportContent;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getDiagnosisStatus() {
        return diagnosisStatus;
    }

    public void setDiagnosisStatus(String diagnosisStatus) {
        this.diagnosisStatus = diagnosisStatus;
    }

    public String getMisunderstandingSummary() {
        return misunderstandingSummary;
    }

    public void setMisunderstandingSummary(String misunderstandingSummary) {
        this.misunderstandingSummary = misunderstandingSummary;
    }

    public Integer getAccelerationIssueFlag() {
        return accelerationIssueFlag;
    }

    public void setAccelerationIssueFlag(Integer accelerationIssueFlag) {
        this.accelerationIssueFlag = accelerationIssueFlag;
    }

    public Integer getForceAnalysisIssueFlag() {
        return forceAnalysisIssueFlag;
    }

    public void setForceAnalysisIssueFlag(Integer forceAnalysisIssueFlag) {
        this.forceAnalysisIssueFlag = forceAnalysisIssueFlag;
    }

    public Integer getSecondLawIssueFlag() {
        return secondLawIssueFlag;
    }

    public void setSecondLawIssueFlag(Integer secondLawIssueFlag) {
        this.secondLawIssueFlag = secondLawIssueFlag;
    }

    public String getReportContent() {
        return reportContent;
    }

    public void setReportContent(String reportContent) {
        this.reportContent = reportContent;
    }
}
