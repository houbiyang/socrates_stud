package com.zhixueban.socrates.common;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Redis 中的学习会话状态模型。
 *
 * <p>当前仅用于约束缓存结构，不承载复杂缓存逻辑。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public class StudySessionCacheState implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

    /**
     * 会话编号。
     */
    private String sessionNo;

    /**
     * 学生主键。
     */
    private Long studentId;

    /**
     * 当前阶段。
     */
    private String currentStage;

    /**
     * 当前会话状态。
     */
    private String sessionStatus;

    /**
     * 当前讨论轮次。
     */
    private Integer currentTurnNo;

    /**
     * 是否可以继续推进。
     */
    private Boolean canAdvance;

    /**
     * 下一阶段。
     */
    private String nextStage;

    /**
     * 最近摘要。
     */
    private String latestSummary;

    /**
     * 最后活跃时间。
     */
    private LocalDateTime lastActiveTime;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 缓存版本。
     */
    private Integer cacheVersion;

    /**
     * 获取学习会话主键。
     *
     * @return 学习会话主键
     */
    public Long getStudySessionId() {
        return studySessionId;
    }

    /**
     * 设置学习会话主键。
     *
     * @param studySessionId 学习会话主键
     */
    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    /**
     * 获取会话编号。
     *
     * @return 会话编号
     */
    public String getSessionNo() {
        return sessionNo;
    }

    /**
     * 设置会话编号。
     *
     * @param sessionNo 会话编号
     */
    public void setSessionNo(String sessionNo) {
        this.sessionNo = sessionNo;
    }

    /**
     * 获取学生主键。
     *
     * @return 学生主键
     */
    public Long getStudentId() {
        return studentId;
    }

    /**
     * 设置学生主键。
     *
     * @param studentId 学生主键
     */
    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    /**
     * 获取当前阶段。
     *
     * @return 当前阶段
     */
    public String getCurrentStage() {
        return currentStage;
    }

    /**
     * 设置当前阶段。
     *
     * @param currentStage 当前阶段
     */
    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    /**
     * 获取当前会话状态。
     *
     * @return 当前会话状态
     */
    public String getSessionStatus() {
        return sessionStatus;
    }

    /**
     * 设置当前会话状态。
     *
     * @param sessionStatus 当前会话状态
     */
    public void setSessionStatus(String sessionStatus) {
        this.sessionStatus = sessionStatus;
    }

    /**
     * 获取当前讨论轮次。
     *
     * @return 当前讨论轮次
     */
    public Integer getCurrentTurnNo() {
        return currentTurnNo;
    }

    /**
     * 设置当前讨论轮次。
     *
     * @param currentTurnNo 当前讨论轮次
     */
    public void setCurrentTurnNo(Integer currentTurnNo) {
        this.currentTurnNo = currentTurnNo;
    }

    /**
     * 获取是否可以继续推进。
     *
     * @return 是否可以继续推进
     */
    public Boolean getCanAdvance() {
        return canAdvance;
    }

    /**
     * 设置是否可以继续推进。
     *
     * @param canAdvance 是否可以继续推进
     */
    public void setCanAdvance(Boolean canAdvance) {
        this.canAdvance = canAdvance;
    }

    /**
     * 获取下一阶段。
     *
     * @return 下一阶段
     */
    public String getNextStage() {
        return nextStage;
    }

    /**
     * 设置下一阶段。
     *
     * @param nextStage 下一阶段
     */
    public void setNextStage(String nextStage) {
        this.nextStage = nextStage;
    }

    /**
     * 获取最近摘要。
     *
     * @return 最近摘要
     */
    public String getLatestSummary() {
        return latestSummary;
    }

    /**
     * 设置最近摘要。
     *
     * @param latestSummary 最近摘要
     */
    public void setLatestSummary(String latestSummary) {
        this.latestSummary = latestSummary;
    }

    /**
     * 获取最后活跃时间。
     *
     * @return 最后活跃时间
     */
    public LocalDateTime getLastActiveTime() {
        return lastActiveTime;
    }

    /**
     * 设置最后活跃时间。
     *
     * @param lastActiveTime 最后活跃时间
     */
    public void setLastActiveTime(LocalDateTime lastActiveTime) {
        this.lastActiveTime = lastActiveTime;
    }

    /**
     * 获取目标知识点主键。
     *
     * @return 目标知识点主键
     */
    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    /**
     * 设置目标知识点主键。
     *
     * @param targetKnowledgePointId 目标知识点主键
     */
    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    /**
     * 获取缓存版本。
     *
     * @return 缓存版本
     */
    public Integer getCacheVersion() {
        return cacheVersion;
    }

    /**
     * 设置缓存版本。
     *
     * @param cacheVersion 缓存版本
     */
    public void setCacheVersion(Integer cacheVersion) {
        this.cacheVersion = cacheVersion;
    }
}
