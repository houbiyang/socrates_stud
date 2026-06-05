package com.zhixueban.socrates.session.agent.model.dto;

/**
 * Agent 请求基类。
 *
 * @author Codex
 * @since 0.0.1
 */
public abstract class AbstractAgentRequest {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 学生主键。
     */
    private Long studentId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 共享状态缓存版本。
     */
    private Integer cacheVersion;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public Integer getCacheVersion() {
        return cacheVersion;
    }

    public void setCacheVersion(Integer cacheVersion) {
        this.cacheVersion = cacheVersion;
    }
}
