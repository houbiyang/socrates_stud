package com.zhixueban.socrates.session.agent.model.dto;

import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 统一消息封装。
 *
 * @author Codex
 * @since 0.0.1
 */
public class AgentMessageEnvelope implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 消息编号。
     */
    private String messageId;

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * Agent 类型。
     */
    private LearningAgentTypeEnum agentType;

    /**
     * 消息类型。
     */
    private AgentMessageTypeEnum messageType;

    /**
     * 所属阶段。
     */
    private String stageCode;

    /**
     * 消息载荷。
     */
    private AgentMessagePayload payload;

    /**
     * 创建时间。
     */
    private LocalDateTime createdTime;

    public String getMessageId() {
        return messageId;
    }

    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public LearningAgentTypeEnum getAgentType() {
        return agentType;
    }

    public void setAgentType(LearningAgentTypeEnum agentType) {
        this.agentType = agentType;
    }

    public AgentMessageTypeEnum getMessageType() {
        return messageType;
    }

    public void setMessageType(AgentMessageTypeEnum messageType) {
        this.messageType = messageType;
    }

    public String getStageCode() {
        return stageCode;
    }

    public void setStageCode(String stageCode) {
        this.stageCode = stageCode;
    }

    public AgentMessagePayload getPayload() {
        return payload;
    }

    public void setPayload(AgentMessagePayload payload) {
        this.payload = payload;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }
}
