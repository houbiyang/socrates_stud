package com.zhixueban.socrates.session.model.vo;

import java.time.LocalDateTime;

/**
 * 讨论轮次响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiscussionTurnResponse {

    /**
     * 轮次主键。
     */
    private Long discussionTurnId;

    /**
     * 轮次编号。
     */
    private Integer turnNo;

    /**
     * 发言角色。
     */
    private String speakerRole;

    /**
     * 阶段编码。
     */
    private String stageCode;

    /**
     * 问题内容。
     */
    private String questionText;

    /**
     * 回答内容。
     */
    private String answerText;

    /**
     * 轮次总结。
     */
    private String turnSummary;

    /**
     * 讨论焦点。
     */
    private String discussionFocus;

    /**
     * 发言 Agent。
     */
    private String speakerAgent;

    /**
     * 消息类型。
     */
    private String messageType;

    /**
     * 证据。
     */
    private String evidence;

    /**
     * 指向的误区标签。
     */
    private String misconceptionTarget;

    /**
     * 综合结论。
     */
    private String synthesisConclusion;

    /**
     * 下一步动作。
     */
    private String nextAction;

    /**
     * 创建时间。
     */
    private LocalDateTime createdAt;

    public Long getDiscussionTurnId() {
        return discussionTurnId;
    }

    public void setDiscussionTurnId(Long discussionTurnId) {
        this.discussionTurnId = discussionTurnId;
    }

    public Integer getTurnNo() {
        return turnNo;
    }

    public void setTurnNo(Integer turnNo) {
        this.turnNo = turnNo;
    }

    public String getSpeakerRole() {
        return speakerRole;
    }

    public void setSpeakerRole(String speakerRole) {
        this.speakerRole = speakerRole;
    }

    public String getStageCode() {
        return stageCode;
    }

    public void setStageCode(String stageCode) {
        this.stageCode = stageCode;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getAnswerText() {
        return answerText;
    }

    public void setAnswerText(String answerText) {
        this.answerText = answerText;
    }

    public String getTurnSummary() {
        return turnSummary;
    }

    public void setTurnSummary(String turnSummary) {
        this.turnSummary = turnSummary;
    }

    public String getDiscussionFocus() {
        return discussionFocus;
    }

    public void setDiscussionFocus(String discussionFocus) {
        this.discussionFocus = discussionFocus;
    }

    public String getSpeakerAgent() {
        return speakerAgent;
    }

    public void setSpeakerAgent(String speakerAgent) {
        this.speakerAgent = speakerAgent;
    }

    public String getMessageType() {
        return messageType;
    }

    public void setMessageType(String messageType) {
        this.messageType = messageType;
    }

    public String getEvidence() {
        return evidence;
    }

    public void setEvidence(String evidence) {
        this.evidence = evidence;
    }

    public String getMisconceptionTarget() {
        return misconceptionTarget;
    }

    public void setMisconceptionTarget(String misconceptionTarget) {
        this.misconceptionTarget = misconceptionTarget;
    }

    public String getSynthesisConclusion() {
        return synthesisConclusion;
    }

    public void setSynthesisConclusion(String synthesisConclusion) {
        this.synthesisConclusion = synthesisConclusion;
    }

    public String getNextAction() {
        return nextAction;
    }

    public void setNextAction(String nextAction) {
        this.nextAction = nextAction;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
