package com.zhixueban.socrates.session.practice.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 结构化反思报告响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredReflectionReportResponse {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 练习前掌握度。
     */
    private Double masteryBefore;

    /**
     * 练习后掌握度。
     */
    private Double masteryAfter;

    /**
     * 已纠正误区。
     */
    private List<String> correctedMisconceptions = new ArrayList<>();

    /**
     * 剩余误区。
     */
    private List<String> remainingMisconceptions = new ArrayList<>();

    /**
     * 学习总结。
     */
    private String learningSummary;

    /**
     * 反思问题。
     */
    private List<String> reflectionQuestions = new ArrayList<>();

    /**
     * 下一步建议。
     */
    private String nextStepSuggestion;

    /**
     * 练习正确率。
     */
    private Double exerciseAccuracy;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public Double getMasteryBefore() {
        return masteryBefore;
    }

    public void setMasteryBefore(Double masteryBefore) {
        this.masteryBefore = masteryBefore;
    }

    public Double getMasteryAfter() {
        return masteryAfter;
    }

    public void setMasteryAfter(Double masteryAfter) {
        this.masteryAfter = masteryAfter;
    }

    public List<String> getCorrectedMisconceptions() {
        return correctedMisconceptions;
    }

    public void setCorrectedMisconceptions(List<String> correctedMisconceptions) {
        this.correctedMisconceptions = correctedMisconceptions;
    }

    public List<String> getRemainingMisconceptions() {
        return remainingMisconceptions;
    }

    public void setRemainingMisconceptions(List<String> remainingMisconceptions) {
        this.remainingMisconceptions = remainingMisconceptions;
    }

    public String getLearningSummary() {
        return learningSummary;
    }

    public void setLearningSummary(String learningSummary) {
        this.learningSummary = learningSummary;
    }

    public List<String> getReflectionQuestions() {
        return reflectionQuestions;
    }

    public void setReflectionQuestions(List<String> reflectionQuestions) {
        this.reflectionQuestions = reflectionQuestions;
    }

    public String getNextStepSuggestion() {
        return nextStepSuggestion;
    }

    public void setNextStepSuggestion(String nextStepSuggestion) {
        this.nextStepSuggestion = nextStepSuggestion;
    }

    public Double getExerciseAccuracy() {
        return exerciseAccuracy;
    }

    public void setExerciseAccuracy(Double exerciseAccuracy) {
        this.exerciseAccuracy = exerciseAccuracy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
