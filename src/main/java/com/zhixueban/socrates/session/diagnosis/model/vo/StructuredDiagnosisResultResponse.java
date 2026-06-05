package com.zhixueban.socrates.session.diagnosis.model.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 结构化诊断结果响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class StructuredDiagnosisResultResponse {

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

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

    /**
     * 诊断摘要。
     */
    private String summary;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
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

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }
}
