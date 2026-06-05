package com.zhixueban.socrates.session.agent.model.dto;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学习会话执行进度状态。
 *
 * @author Codex
 * @since 0.0.1
 */
public class SessionProgressState implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 当前讨论轮次。
     */
    private Integer currentTurnNo;

    /**
     * 最大讨论轮次。
     */
    private Integer maxDiscussionRoundCount;

    /**
     * 当前返工次数。
     */
    private Integer currentReworkCount;

    /**
     * 最大返工次数。
     */
    private Integer maxReworkCount;

    /**
     * 是否可继续推进。
     */
    private Boolean canAdvance;

    /**
     * 下一阶段。
     */
    private String nextStage;

    /**
     * 当前进度摘要。
     */
    private String latestSummary;

    public Integer getCurrentTurnNo() {
        return currentTurnNo;
    }

    public void setCurrentTurnNo(Integer currentTurnNo) {
        this.currentTurnNo = currentTurnNo;
    }

    public Integer getMaxDiscussionRoundCount() {
        return maxDiscussionRoundCount;
    }

    public void setMaxDiscussionRoundCount(Integer maxDiscussionRoundCount) {
        this.maxDiscussionRoundCount = maxDiscussionRoundCount;
    }

    public Integer getCurrentReworkCount() {
        return currentReworkCount;
    }

    public void setCurrentReworkCount(Integer currentReworkCount) {
        this.currentReworkCount = currentReworkCount;
    }

    public Integer getMaxReworkCount() {
        return maxReworkCount;
    }

    public void setMaxReworkCount(Integer maxReworkCount) {
        this.maxReworkCount = maxReworkCount;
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
}
