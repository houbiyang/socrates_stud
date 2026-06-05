package com.zhixueban.socrates.session.agent.model.dto;

/**
 * 引导师 Agent 请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ModeratorAgentRequest extends AbstractAgentRequest {

    /**
     * 讨论主题。
     */
    private String discussionTopic;

    /**
     * 当前轮次。
     */
    private Integer roundNo;

    public String getDiscussionTopic() {
        return discussionTopic;
    }

    public void setDiscussionTopic(String discussionTopic) {
        this.discussionTopic = discussionTopic;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
