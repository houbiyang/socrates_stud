package com.zhixueban.socrates.session.discussion.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;

/**
 * 结构化讨论消息响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredDiscussionMessageResponse {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 讨论焦点。
     */
    private String discussionFocus;

    /**
     * 讨论轮次。
     */
    private Integer roundNo;

    /**
     * 发言 Agent。
     */
    private String speakerAgent;

    /**
     * 消息类型。
     */
    private String messageType;

    /**
     * 论点标题。
     */
    private String argumentTitle;

    /**
     * 论点内容。
     */
    private String argumentContent;

    /**
     * 证据。
     */
    private String evidence;

    /**
     * 指向的误区标签。
     */
    private String misconceptionTarget;

    /**
     * 学生介入占位。
     */
    private String studentIntervention;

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

    public String getDiscussionFocus() {
        return discussionFocus;
    }

    public void setDiscussionFocus(String discussionFocus) {
        this.discussionFocus = discussionFocus;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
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

    public String getArgumentTitle() {
        return argumentTitle;
    }

    public void setArgumentTitle(String argumentTitle) {
        this.argumentTitle = argumentTitle;
    }

    public String getArgumentContent() {
        return argumentContent;
    }

    public void setArgumentContent(String argumentContent) {
        this.argumentContent = argumentContent;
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

    public String getStudentIntervention() {
        return studentIntervention;
    }

    public void setStudentIntervention(String studentIntervention) {
        this.studentIntervention = studentIntervention;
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
