package com.zhixueban.socrates.session.agent.model.vo;

/**
 * 引导师 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ModeratorAgentResponse extends AbstractAgentResponse {

    /**
     * 讨论主题。
     */
    private String discussionTopic;

    /**
     * 轮次引导语。
     */
    private String discussionBrief;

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

    public String getDiscussionBrief() {
        return discussionBrief;
    }

    public void setDiscussionBrief(String discussionBrief) {
        this.discussionBrief = discussionBrief;
    }

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }
}
