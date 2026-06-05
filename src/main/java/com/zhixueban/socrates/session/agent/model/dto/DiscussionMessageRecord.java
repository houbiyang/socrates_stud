package com.zhixueban.socrates.session.agent.model.dto;

import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 讨论消息记录。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiscussionMessageRecord implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 轮内发言序号。
     */
    private Integer turnNo;

    /**
     * 发言 Agent 类型。
     */
    private LearningAgentTypeEnum speakerAgentType;

    /**
     * 消息类型。
     */
    private AgentMessageTypeEnum messageType;

    /**
     * 发言角色说明。
     */
    private String speakerRole;

    /**
     * 发言摘要。
     */
    private String summary;

    /**
     * 发言正文。
     */
    private String content;

    /**
     * 学生介入占位。
     */
    private String studentInterventionPlaceholder;

    /**
     * 创建时间。
     */
    private LocalDateTime createdTime;

    public Integer getTurnNo() {
        return turnNo;
    }

    public void setTurnNo(Integer turnNo) {
        this.turnNo = turnNo;
    }

    public LearningAgentTypeEnum getSpeakerAgentType() {
        return speakerAgentType;
    }

    public void setSpeakerAgentType(LearningAgentTypeEnum speakerAgentType) {
        this.speakerAgentType = speakerAgentType;
    }

    public AgentMessageTypeEnum getMessageType() {
        return messageType;
    }

    public void setMessageType(AgentMessageTypeEnum messageType) {
        this.messageType = messageType;
    }

    public String getSpeakerRole() {
        return speakerRole;
    }

    public void setSpeakerRole(String speakerRole) {
        this.speakerRole = speakerRole;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getStudentInterventionPlaceholder() {
        return studentInterventionPlaceholder;
    }

    public void setStudentInterventionPlaceholder(String studentInterventionPlaceholder) {
        this.studentInterventionPlaceholder = studentInterventionPlaceholder;
    }

    public LocalDateTime getCreatedTime() {
        return createdTime;
    }

    public void setCreatedTime(LocalDateTime createdTime) {
        this.createdTime = createdTime;
    }
}
