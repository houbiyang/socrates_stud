package com.zhixueban.socrates.session.model.vo;

/**
 * 学习会话操作响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionOperateResponse {

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

    /**
     * 学习会话编号。
     */
    private String sessionNo;

    /**
     * 当前状态。
     */
    private LearningSessionStateResponse state;

    /**
     * 操作说明。
     */
    private String message;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public String getSessionNo() {
        return sessionNo;
    }

    public void setSessionNo(String sessionNo) {
        this.sessionNo = sessionNo;
    }

    public LearningSessionStateResponse getState() {
        return state;
    }

    public void setState(LearningSessionStateResponse state) {
        this.state = state;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
