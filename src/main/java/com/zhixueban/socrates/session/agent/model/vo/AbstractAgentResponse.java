package com.zhixueban.socrates.session.agent.model.vo;

import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;
import com.zhixueban.socrates.session.agent.model.dto.AgentMessageEnvelope;

/**
 * Agent 响应基类。
 *
 * @author Codex
 * @since 0.0.1
 */
public abstract class AbstractAgentResponse {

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
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 结构化输出消息。
     */
    private AgentMessageEnvelope outputMessage;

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

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public AgentMessageEnvelope getOutputMessage() {
        return outputMessage;
    }

    public void setOutputMessage(AgentMessageEnvelope outputMessage) {
        this.outputMessage = outputMessage;
    }
}
