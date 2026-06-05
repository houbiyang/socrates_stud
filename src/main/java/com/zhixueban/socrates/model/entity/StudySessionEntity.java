package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

import java.time.LocalDateTime;

/**
 * 学习会话实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("study_session")
public class StudySessionEntity extends BaseEntity {

    /**
     * 学习会话编号。
     */
    @Column("session_no")
    private String sessionNo;

    /**
     * 学生主键。
     */
    @Column("student_id")
    private Long studentId;

    /**
     * 学科名称。
     */
    @Column("subject_name")
    private String subjectName;

    /**
     * 模块名称。
     */
    @Column("module_name")
    private String moduleName;

    /**
     * 会话状态。
     */
    @Column("session_status")
    private String sessionStatus;

    /**
     * 当前阶段。
     */
    @Column("current_stage")
    private String currentStage;

    /**
     * 目标摘要。
     */
    @Column("target_summary")
    private String targetSummary;

    /**
     * 最近总结。
     */
    @Column("latest_summary")
    private String latestSummary;

    /**
     * 开始时间。
     */
    @Column("started_time")
    private LocalDateTime startedTime;

    /**
     * 结束时间。
     */
    @Column("finished_time")
    private LocalDateTime finishedTime;

    public String getSessionNo() {
        return sessionNo;
    }

    public void setSessionNo(String sessionNo) {
        this.sessionNo = sessionNo;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getSessionStatus() {
        return sessionStatus;
    }

    public void setSessionStatus(String sessionStatus) {
        this.sessionStatus = sessionStatus;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public void setCurrentStage(String currentStage) {
        this.currentStage = currentStage;
    }

    public String getTargetSummary() {
        return targetSummary;
    }

    public void setTargetSummary(String targetSummary) {
        this.targetSummary = targetSummary;
    }

    public String getLatestSummary() {
        return latestSummary;
    }

    public void setLatestSummary(String latestSummary) {
        this.latestSummary = latestSummary;
    }

    public LocalDateTime getStartedTime() {
        return startedTime;
    }

    public void setStartedTime(LocalDateTime startedTime) {
        this.startedTime = startedTime;
    }

    public LocalDateTime getFinishedTime() {
        return finishedTime;
    }

    public void setFinishedTime(LocalDateTime finishedTime) {
        this.finishedTime = finishedTime;
    }
}
