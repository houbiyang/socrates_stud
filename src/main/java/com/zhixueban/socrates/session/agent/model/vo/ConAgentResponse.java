package com.zhixueban.socrates.session.agent.model.vo;

/**
 * 反方 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ConAgentResponse extends AbstractAgentResponse {

    /**
     * 反方论点标题。
     */
    private String argumentTitle;

    /**
     * 反方论证。
     */
    private String counterArgument;

    /**
     * 当前轮次。
     */
    private Integer roundNo;

    public String getArgumentTitle() {
        return argumentTitle;
    }

    public void setArgumentTitle(String argumentTitle) {
        this.argumentTitle = argumentTitle;
    }

    public String getCounterArgument() {
        return counterArgument;
    }

    public void setCounterArgument(String counterArgument) {
        this.counterArgument = counterArgument;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
