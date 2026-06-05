package com.zhixueban.socrates.session.model.vo;

import java.time.LocalDateTime;

/**
 * 学习会话阶段事件响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionStageEventResponse {

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

    /**
     * 学习会话编号。
     */
    private String sessionNo;

    /**
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 会话状态。
     */
    private String sessionStatus;

    /**
     * 事件说明。
     */
    private String message;

    /**
     * 事件发生时间。
     */
    private LocalDateTime eventTime;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public String getSessionNo() {
        return sessionNo;
    }

    public void setSessionNo(String sessionNo) {
        this.sessionNo = sessionNo;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public String getSessionStatus() {
        return sessionStatus;
    }

    public void setSessionStatus(String sessionStatus) {
        this.sessionStatus = sessionStatus;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public LocalDateTime getEventTime() {
        return eventTime;
    }

    public void setEventTime(LocalDateTime eventTime) {
        this.eventTime = eventTime;
    }
}
