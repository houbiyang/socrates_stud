package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 诊断报告知识点关联实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("diagnosis_report_knowledge_point")
public class DiagnosisReportKnowledgePointEntity extends BaseEntity {

    /**
     * 诊断报告主键。
     */
    @Column("diagnosis_report_id")
    private Long diagnosisReportId;

    /**
     * 知识点主键。
     */
    @Column("knowledge_point_id")
    private Long knowledgePointId;

    /**
     * 问题类型。
     */
    @Column("issue_type")
    private String issueType;

    /**
     * 掌握程度。
     */
    @Column("mastery_level")
    private String masteryLevel;

    /**
     * 问题摘要。
     */
    @Column("issue_summary")
    private String issueSummary;

    public Long getDiagnosisReportId() {
        return diagnosisReportId;
    }

    public void setDiagnosisReportId(Long diagnosisReportId) {
        this.diagnosisReportId = diagnosisReportId;
    }

    public Long getKnowledgePointId() {
        return knowledgePointId;
    }

    public void setKnowledgePointId(Long knowledgePointId) {
        this.knowledgePointId = knowledgePointId;
    }

    public String getIssueType() {
        return issueType;
    }

    public void setIssueType(String issueType) {
        this.issueType = issueType;
    }

    public String getMasteryLevel() {
        return masteryLevel;
    }

    public void setMasteryLevel(String masteryLevel) {
        this.masteryLevel = masteryLevel;
    }

    public String getIssueSummary() {
        return issueSummary;
    }

    public void setIssueSummary(String issueSummary) {
        this.issueSummary = issueSummary;
    }
}
