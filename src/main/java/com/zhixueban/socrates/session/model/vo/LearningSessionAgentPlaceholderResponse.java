package com.zhixueban.socrates.session.model.vo;

/**
 * 后续 Agent 编排预留响应。
 *
 * <p>当前仅返回占位信息，不执行真实 Agent 调用。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionAgentPlaceholderResponse {

    /**
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 下一步预期动作。
     */
    private String expectedAction;

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public String getExpectedAction() {
        return expectedAction;
    }

    public void setExpectedAction(String expectedAction) {
        this.expectedAction = expectedAction;
    }
}
