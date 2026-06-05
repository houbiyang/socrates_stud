package com.zhixueban.socrates.session.agent.model.dto;

import com.zhixueban.socrates.session.agent.enums.AgentExecutionStatusEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Agent 协调执行结果。
 *
 * @author Codex
 * @since 0.0.1
 */
public class AgentExecutionResult implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 源阶段。
     */
    private String sourceStage;

    /**
     * 目标阶段。
     */
    private String targetStage;

    /**
     * 执行状态。
     */
    private AgentExecutionStatusEnum executionStatus;

    /**
     * 执行过的 Agent。
     */
    private List<LearningAgentTypeEnum> executedAgents = new ArrayList<>();

    /**
     * 结构化消息列表。
     */
    private List<AgentMessageEnvelope> generatedMessages = new ArrayList<>();

    /**
     * 最新摘要。
     */
    private String latestSummary;

    /**
     * 是否可继续推进。
     */
    private Boolean canAdvance;

    /**
     * 下一阶段。
     */
    private String nextStage;

    /**
     * 执行后共享状态。
     */
    private LearningSessionSharedState sharedState;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public String getSourceStage() {
        return sourceStage;
    }

    public void setSourceStage(String sourceStage) {
        this.sourceStage = sourceStage;
    }

    public String getTargetStage() {
        return targetStage;
    }

    public void setTargetStage(String targetStage) {
        this.targetStage = targetStage;
    }

    public AgentExecutionStatusEnum getExecutionStatus() {
        return executionStatus;
    }

    public void setExecutionStatus(AgentExecutionStatusEnum executionStatus) {
        this.executionStatus = executionStatus;
    }

    public List<LearningAgentTypeEnum> getExecutedAgents() {
        return executedAgents;
    }

    public void setExecutedAgents(List<LearningAgentTypeEnum> executedAgents) {
        this.executedAgents = executedAgents;
    }

    public List<AgentMessageEnvelope> getGeneratedMessages() {
        return generatedMessages;
    }

    public void setGeneratedMessages(List<AgentMessageEnvelope> generatedMessages) {
        this.generatedMessages = generatedMessages;
    }

    public String getLatestSummary() {
        return latestSummary;
    }

    public void setLatestSummary(String latestSummary) {
        this.latestSummary = latestSummary;
    }

    public Boolean getCanAdvance() {
        return canAdvance;
    }

    public void setCanAdvance(Boolean canAdvance) {
        this.canAdvance = canAdvance;
    }

    public String getNextStage() {
        return nextStage;
    }

    public void setNextStage(String nextStage) {
        this.nextStage = nextStage;
    }

    public LearningSessionSharedState getSharedState() {
        return sharedState;
    }

    public void setSharedState(LearningSessionSharedState sharedState) {
        this.sharedState = sharedState;
    }
}
