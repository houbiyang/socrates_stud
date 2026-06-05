package com.zhixueban.socrates.session.practice.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 结构化练习题响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredExerciseItemResponse {

    /**
     * 练习题主键。
     */
    private Long exerciseItemId;

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 资源包主键。
     */
    private Long resourceBundleId;

    /**
     * 题目类型。
     */
    private String questionType;

    /**
     * 难度等级。
     */
    private String difficultyLevel;

    /**
     * 题干。
     */
    private String questionStem;

    /**
     * 选项列表。
     */
    private List<ExerciseOptionResponse> options = new ArrayList<>();

    /**
     * 正确答案。
     */
    private String correctAnswer;

    /**
     * 解析。
     */
    private String explanation;

    /**
     * 指向误区。
     */
    private String misconceptionTarget;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    public Long getExerciseItemId() {
        return exerciseItemId;
    }

    public void setExerciseItemId(Long exerciseItemId) {
        this.exerciseItemId = exerciseItemId;
    }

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

    public Long getResourceBundleId() {
        return resourceBundleId;
    }

    public void setResourceBundleId(Long resourceBundleId) {
        this.resourceBundleId = resourceBundleId;
    }

    public String getQuestionType() {
        return questionType;
    }

    public void setQuestionType(String questionType) {
        this.questionType = questionType;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public String getQuestionStem() {
        return questionStem;
    }

    public void setQuestionStem(String questionStem) {
        this.questionStem = questionStem;
    }

    public List<ExerciseOptionResponse> getOptions() {
        return options;
    }

    public void setOptions(List<ExerciseOptionResponse> options) {
        this.options = options;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public String getMisconceptionTarget() {
        return misconceptionTarget;
    }

    public void setMisconceptionTarget(String misconceptionTarget) {
        this.misconceptionTarget = misconceptionTarget;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
