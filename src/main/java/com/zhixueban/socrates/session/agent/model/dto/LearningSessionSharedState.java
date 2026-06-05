package com.zhixueban.socrates.session.agent.model.dto;

import com.zhixueban.socrates.session.agent.model.vo.DiagnosticAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.PlannerAgentResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 学习会话共享状态对象。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionSharedState implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 学习会话编号。
     */
    private String sessionNo;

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
     * 诊断结果。
     */
    private DiagnosticAgentResponse diagnosis;

    /**
     * 学习规划。
     */
    private PlannerAgentResponse learningPlan;

    /**
     * 讨论轮次。
     */
    private List<DiscussionRoundState> discussionRounds = new ArrayList<>();

    /**
     * 资源包。
     */
    private StructuredResourceBundleResponse resourceBundle;

    /**
     * 练习题。
     */
    private List<StructuredExerciseItemResponse> exerciseItems = new ArrayList<>();

    /**
     * 练习记录。
     */
    private List<StructuredExerciseRecordResponse> exerciseRecords = new ArrayList<>();

    /**
     * 反思报告。
     */
    private StructuredReflectionReportResponse reflectionReport;

    /**
     * 当前进度。
     */
    private SessionProgressState currentProgress;

    /**
     * 缓存版本。
     */
    private Integer cacheVersion;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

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

    public DiagnosticAgentResponse getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(DiagnosticAgentResponse diagnosis) {
        this.diagnosis = diagnosis;
    }

    public PlannerAgentResponse getLearningPlan() {
        return learningPlan;
    }

    public void setLearningPlan(PlannerAgentResponse learningPlan) {
        this.learningPlan = learningPlan;
    }

    public List<DiscussionRoundState> getDiscussionRounds() {
        return discussionRounds;
    }

    public void setDiscussionRounds(List<DiscussionRoundState> discussionRounds) {
        this.discussionRounds = discussionRounds;
    }

    public StructuredResourceBundleResponse getResourceBundle() {
        return resourceBundle;
    }

    public void setResourceBundle(StructuredResourceBundleResponse resourceBundle) {
        this.resourceBundle = resourceBundle;
    }

    public List<StructuredExerciseItemResponse> getExerciseItems() {
        return exerciseItems;
    }

    public void setExerciseItems(List<StructuredExerciseItemResponse> exerciseItems) {
        this.exerciseItems = exerciseItems;
    }

    public List<StructuredExerciseRecordResponse> getExerciseRecords() {
        return exerciseRecords;
    }

    public void setExerciseRecords(List<StructuredExerciseRecordResponse> exerciseRecords) {
        this.exerciseRecords = exerciseRecords;
    }

    public StructuredReflectionReportResponse getReflectionReport() {
        return reflectionReport;
    }

    public void setReflectionReport(StructuredReflectionReportResponse reflectionReport) {
        this.reflectionReport = reflectionReport;
    }

    public SessionProgressState getCurrentProgress() {
        return currentProgress;
    }

    public void setCurrentProgress(SessionProgressState currentProgress) {
        this.currentProgress = currentProgress;
    }

    public Integer getCacheVersion() {
        return cacheVersion;
    }

    public void setCacheVersion(Integer cacheVersion) {
        this.cacheVersion = cacheVersion;
    }
}
