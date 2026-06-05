package com.zhixueban.socrates.session.agent.model.vo;

import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisEvidenceResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 诊断师 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosticAgentResponse extends AbstractAgentResponse {

    /**
     * 误区摘要。
     */
    private String misunderstandingSummary;

    /**
     * 诊断内容。
     */
    private String diagnosisContent;

    /**
     * 加速度误区标记。
     */
    private Integer accelerationIssueFlag;

    /**
     * 受力分析误区标记。
     */
    private Integer forceAnalysisIssueFlag;

    /**
     * 牛顿第二定律误区标记。
     */
    private Integer secondLawIssueFlag;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 掌握度，取值范围 0 到 1。
     */
    private Double mastery;

    /**
     * 置信度，取值范围 0 到 1。
     */
    private Double confidence;

    /**
     * 前序知识缺口。
     */
    private List<String> prerequisiteGaps = new ArrayList<>();

    /**
     * 误区标签。
     */
    private List<String> misconceptionTags = new ArrayList<>();

    /**
     * 诊断证据。
     */
    private List<DiagnosisEvidenceResponse> evidence = new ArrayList<>();

    /**
     * 是否建议进入深度讨论。
     */
    private Boolean needDiscussion;

    public String getMisunderstandingSummary() {
        return misunderstandingSummary;
    }

    public void setMisunderstandingSummary(String misunderstandingSummary) {
        this.misunderstandingSummary = misunderstandingSummary;
    }

    public String getDiagnosisContent() {
        return diagnosisContent;
    }

    public void setDiagnosisContent(String diagnosisContent) {
        this.diagnosisContent = diagnosisContent;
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

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public Double getMastery() {
        return mastery;
    }

    public void setMastery(Double mastery) {
        this.mastery = mastery;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public List<String> getPrerequisiteGaps() {
        return prerequisiteGaps;
    }

    public void setPrerequisiteGaps(List<String> prerequisiteGaps) {
        this.prerequisiteGaps = prerequisiteGaps;
    }

    public List<String> getMisconceptionTags() {
        return misconceptionTags;
    }

    public void setMisconceptionTags(List<String> misconceptionTags) {
        this.misconceptionTags = misconceptionTags;
    }

    public List<DiagnosisEvidenceResponse> getEvidence() {
        return evidence;
    }

    public void setEvidence(List<DiagnosisEvidenceResponse> evidence) {
        this.evidence = evidence;
    }

    public Boolean getNeedDiscussion() {
        return needDiscussion;
    }

    public void setNeedDiscussion(Boolean needDiscussion) {
        this.needDiscussion = needDiscussion;
    }
}
