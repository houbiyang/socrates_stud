package com.zhixueban.socrates.session.practice.model.vo;

import java.time.LocalDateTime;

/**
 * 结构化练习记录响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class StructuredExerciseRecordResponse {

    /**
     * 练习记录主键。
     */
    private Long exerciseRecordId;

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 练习题主键。
     */
    private Long exerciseItemId;

    /**
     * 学生提交答案。
     */
    private String submittedAnswer;

    /**
     * 正确答案。
     */
    private String correctAnswer;

    /**
     * 是否正确。
     */
    private Boolean correct;

    /**
     * 得分。
     */
    private Double score;

    /**
     * 错误类型。
     */
    private String errorType;

    /**
     * 命中的误区标签。
     */
    private String misconceptionHit;

    /**
     * 反馈。
     */
    private String feedback;

    /**
     * 提交时间。
     */
    private LocalDateTime submittedAt;

    public Long getExerciseRecordId() {
        return exerciseRecordId;
    }

    public void setExerciseRecordId(Long exerciseRecordId) {
        this.exerciseRecordId = exerciseRecordId;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getExerciseItemId() {
        return exerciseItemId;
    }

    public void setExerciseItemId(Long exerciseItemId) {
        this.exerciseItemId = exerciseItemId;
    }

    public String getSubmittedAnswer() {
        return submittedAnswer;
    }

    public void setSubmittedAnswer(String submittedAnswer) {
        this.submittedAnswer = submittedAnswer;
    }

    public String getCorrectAnswer() {
        return correctAnswer;
    }

    public void setCorrectAnswer(String correctAnswer) {
        this.correctAnswer = correctAnswer;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public void setCorrect(Boolean correct) {
        this.correct = correct;
    }

    public Double getScore() {
        return score;
    }

    public void setScore(Double score) {
        this.score = score;
    }

    public String getErrorType() {
        return errorType;
    }

    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    public String getMisconceptionHit() {
        return misconceptionHit;
    }

    public void setMisconceptionHit(String misconceptionHit) {
        this.misconceptionHit = misconceptionHit;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setFeedback(String feedback) {
        this.feedback = feedback;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }
}
