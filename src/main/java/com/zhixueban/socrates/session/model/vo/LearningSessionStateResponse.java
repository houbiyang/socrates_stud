package com.zhixueban.socrates.session.model.vo;

import java.time.LocalDateTime;

/**
 * 学习会话状态响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionStateResponse {

    /**
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 会话状态。
     */
    private String sessionStatus;

    /**
     * 当前讨论轮次。
     */
    private Integer currentTurnNo;

    /**
     * 是否可继续推进。
     */
    private Boolean canAdvance;

    /**
     * 下一阶段。
     */
    private String nextStage;

    /**
     * 最近摘要。
     */
    private String latestSummary;

    /**
     * 最后活跃时间。
     */
    private LocalDateTime lastActiveTime;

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

    public Integer getCurrentTurnNo() {
        return currentTurnNo;
    }

    public void setCurrentTurnNo(Integer currentTurnNo) {
        this.currentTurnNo = currentTurnNo;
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

    public String getLatestSummary() {
        return latestSummary;
    }

    public void setLatestSummary(String latestSummary) {
        this.latestSummary = latestSummary;
    }

    public LocalDateTime getLastActiveTime() {
        return lastActiveTime;
    }

    public void setLastActiveTime(LocalDateTime lastActiveTime) {
        this.lastActiveTime = lastActiveTime;
    }
}
