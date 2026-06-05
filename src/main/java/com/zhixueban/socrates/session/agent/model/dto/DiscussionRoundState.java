package com.zhixueban.socrates.session.agent.model.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 讨论轮次共享状态。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiscussionRoundState implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 轮次编号。
     */
    private Integer roundNo;

    /**
     * 最大轮次。
     */
    private Integer maxRoundNo;

    /**
     * 轮次主题。
     */
    private String roundTopic;

    /**
     * 是否结束。
     */
    private Boolean finished;

    /**
     * 学生介入占位。
     */
    private String studentInterventionPlaceholder;

    /**
     * 轮次消息记录。
     */
    private List<DiscussionMessageRecord> messageRecords = new ArrayList<>();

    public Integer getRoundNo() {
        return roundNo;
    }

    public void setRoundNo(Integer roundNo) {
        this.roundNo = roundNo;
    }

    public Integer getMaxRoundNo() {
        return maxRoundNo;
    }

    public void setMaxRoundNo(Integer maxRoundNo) {
        this.maxRoundNo = maxRoundNo;
    }

    public String getRoundTopic() {
        return roundTopic;
    }

    public void setRoundTopic(String roundTopic) {
        this.roundTopic = roundTopic;
    }

    public Boolean getFinished() {
        return finished;
    }

    public void setFinished(Boolean finished) {
        this.finished = finished;
    }

    public String getStudentInterventionPlaceholder() {
        return studentInterventionPlaceholder;
    }

    public void setStudentInterventionPlaceholder(String studentInterventionPlaceholder) {
        this.studentInterventionPlaceholder = studentInterventionPlaceholder;
    }

    public List<DiscussionMessageRecord> getMessageRecords() {
        return messageRecords;
    }

    public void setMessageRecords(List<DiscussionMessageRecord> messageRecords) {
        this.messageRecords = messageRecords;
    }
}
