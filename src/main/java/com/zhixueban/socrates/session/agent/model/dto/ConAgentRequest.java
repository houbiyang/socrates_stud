package com.zhixueban.socrates.session.agent.model.dto;

/**
 * 反方 Agent 请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ConAgentRequest extends AbstractAgentRequest {

    /**
     * 反驳命题。
     */
    private String thesis;

    /**
     * 当前轮次。
     */
    private Integer roundNo;

    public String getThesis() {
        return thesis;
    }

    public void setThesis(String thesis) {
        this.thesis = thesis;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
