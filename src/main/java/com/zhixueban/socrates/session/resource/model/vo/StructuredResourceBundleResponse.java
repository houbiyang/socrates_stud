package com.zhixueban.socrates.session.resource.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 结构化资源包响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredResourceBundleResponse {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 资源标题。
     */
    private String title;

    /**
     * 讲解内容。
     */
    private String explanation;

    /**
     * 概念图文本。
     */
    private String conceptMap;

    /**
     * 误区纠偏内容。
     */
    private String misconceptionCorrection;

    /**
     * 讨论总结。
     */
    private String discussionSummary;

    /**
     * 资源类型。
     */
    private String resourceType;

    /**
     * 难度等级。
     */
    private String difficultyLevel;

    /**
     * 审核状态。
     */
    private String reviewStatus;

    /**
     * 审核问题。
     */
    private List<String> reviewIssues = new ArrayList<>();

    /**
     * 审核时间。
     */
    private LocalDateTime reviewedAt;

    /**
     * 返工次数。
     */
    private Integer retryCount;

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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getConceptMap() {
        return conceptMap;
    }

    public void setConceptMap(String conceptMap) {
        this.conceptMap = conceptMap;
    }

    public String getMisconceptionCorrection() {
        return misconceptionCorrection;
    }

    public void setMisconceptionCorrection(String misconceptionCorrection) {
        this.misconceptionCorrection = misconceptionCorrection;
    }

    public String getDiscussionSummary() {
        return discussionSummary;
    }

    public void setDiscussionSummary(String discussionSummary) {
        this.discussionSummary = discussionSummary;
    }

    public String getResourceType() {
        return resourceType;
    }

    public void setResourceType(String resourceType) {
        this.resourceType = resourceType;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public String getReviewStatus() {
        return reviewStatus;
    }

    public void setReviewStatus(String reviewStatus) {
        this.reviewStatus = reviewStatus;
    }

    public List<String> getReviewIssues() {
        return reviewIssues;
    }

    public void setReviewIssues(List<String> reviewIssues) {
        this.reviewIssues = reviewIssues;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
