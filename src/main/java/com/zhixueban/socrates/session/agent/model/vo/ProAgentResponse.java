package com.zhixueban.socrates.session.agent.model.vo;

/**
 * 正方 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ProAgentResponse extends AbstractAgentResponse {

    /**
     * 论点标题。
     */
    private String argumentTitle;

    /**
     * 正方论证。
     */
    private String thesisArgument;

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

    public String getThesisArgument() {
        return thesisArgument;
    }

    public void setThesisArgument(String thesisArgument) {
        this.thesisArgument = thesisArgument;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
