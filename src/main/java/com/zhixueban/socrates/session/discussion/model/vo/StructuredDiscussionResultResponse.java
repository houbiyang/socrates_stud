package com.zhixueban.socrates.session.discussion.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 结构化讨论结果响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredDiscussionResultResponse {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 是否跳过讨论。
     */
    private Boolean skipped;

    /**
     * 跳过原因。
     */
    private String skipReason;

    /**
     * 讨论焦点列表。
     */
    private List<String> discussionFocus = new ArrayList<>();

    /**
     * 讨论消息列表。
     */
    private List<StructuredDiscussionMessageResponse> messages = new ArrayList<>();

    /**
     * 综合结论。
     */
    private String synthesisConclusion;

    /**
     * 下一步动作。
     */
    private String nextAction;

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

    public Boolean getSkipped() {
        return skipped;
    }

    public void setSkipped(Boolean skipped) {
        this.skipped = skipped;
    }

    public String getSkipReason() {
        return skipReason;
    }

    public void setSkipReason(String skipReason) {
        this.skipReason = skipReason;
    }

    public List<String> getDiscussionFocus() {
        return discussionFocus;
    }

    public void setDiscussionFocus(List<String> discussionFocus) {
        this.discussionFocus = discussionFocus;
    }

    public List<StructuredDiscussionMessageResponse> getMessages() {
        return messages;
    }

    public void setMessages(List<StructuredDiscussionMessageResponse> messages) {
        this.messages = messages;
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
}
