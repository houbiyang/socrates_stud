package com.zhixueban.socrates.session.agent.model.dto;

import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;

import java.io.Serial;
import java.io.Serializable;

/**
 * 阶段准入与退出规则骨架。
 *
 * @author Codex
 * @since 0.0.1
 */
public class SessionStageGateRule implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 所属阶段。
     */
    private LearningSessionFlowStageEnum stage;

    /**
     * 准入条件描述。
     */
    private String entryCondition;

    /**
     * 终止条件描述。
     */
    private String exitCondition;

    /**
     * 最大讨论轮次。
     */
    private Integer maxDiscussionRoundCount;

    /**
     * 最大返工次数。
     */
    private Integer maxReworkCount;

    /**
     * 是否终态。
     */
    private Boolean terminalStage;

    public LearningSessionFlowStageEnum getStage() {
        return stage;
    }

    public void setStage(LearningSessionFlowStageEnum stage) {
        this.stage = stage;
    }

    public String getEntryCondition() {
        return entryCondition;
    }

    public void setEntryCondition(String entryCondition) {
        this.entryCondition = entryCondition;
    }

    public String getExitCondition() {
        return exitCondition;
    }

    public void setExitCondition(String exitCondition) {
        this.exitCondition = exitCondition;
    }

    public Integer getMaxDiscussionRoundCount() {
        return maxDiscussionRoundCount;
    }

    public void setMaxDiscussionRoundCount(Integer maxDiscussionRoundCount) {
        this.maxDiscussionRoundCount = maxDiscussionRoundCount;
    }

    public Integer getMaxReworkCount() {
        return maxReworkCount;
    }

    public void setMaxReworkCount(Integer maxReworkCount) {
        this.maxReworkCount = maxReworkCount;
    }

    public Boolean getTerminalStage() {
        return terminalStage;
    }

    public void setTerminalStage(Boolean terminalStage) {
        this.terminalStage = terminalStage;
    }
}
