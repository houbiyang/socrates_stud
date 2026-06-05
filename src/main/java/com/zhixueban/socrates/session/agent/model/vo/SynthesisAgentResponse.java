package com.zhixueban.socrates.session.agent.model.vo;

/**
 * 综合 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class SynthesisAgentResponse extends AbstractAgentResponse {

    /**
     * 综合标题。
     */
    private String synthesisTitle;

    /**
     * 综合结论。
     */
    private String synthesisArgument;

    /**
     * 会话总结。
     */
    private String sessionSummary;

    /**
     * 当前轮次。
     */
    private Integer roundNo;

    public String getSynthesisTitle() {
        return synthesisTitle;
    }

    public void setSynthesisTitle(String synthesisTitle) {
        this.synthesisTitle = synthesisTitle;
    }

    public String getSynthesisArgument() {
        return synthesisArgument;
    }

    public void setSynthesisArgument(String synthesisArgument) {
        this.synthesisArgument = synthesisArgument;
    }

    public String getSessionSummary() {
        return sessionSummary;
    }

    public void setSessionSummary(String sessionSummary) {
        this.sessionSummary = sessionSummary;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
