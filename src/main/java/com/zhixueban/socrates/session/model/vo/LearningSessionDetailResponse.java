package com.zhixueban.socrates.session.model.vo;

import java.util.List;

/**
 * 学习会话详情响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionDetailResponse {

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

    /**
     * 学习会话编号。
     */
    private String sessionNo;

    /**
     * 学生主键。
     */
    private Long studentId;

    /**
     * 学科名称。
     */
    private String subjectName;

    /**
     * 模块名称。
     */
    private String moduleName;

    /**
     * 目标摘要。
     */
    private String targetSummary;

    /**
     * 最近摘要。
     */
    private String latestSummary;

    /**
     * 会话状态。
     */
    private LearningSessionStateResponse state;

    /**
     * 诊断报告摘要。
     */
    private DiagnosisReportSummaryResponse diagnosisReport;

    /**
     * 学习规划摘要。
     */
    private LearningPlanSummaryResponse learningPlan;

    /**
     * 讨论轮次列表。
     */
    private List<DiscussionTurnResponse> discussionTurns;

    /**
     * Provider 灰度观测摘要。
     */
    private ProviderSummaryResponse providerSummary;

    /**
     * 发生 fallback 的阶段列表。
     */
    private List<String> fallbackStages;

    /**
     * 最近一次 AI 错误摘要。
     */
    private String lastAiErrorSummary;

    /**
     * 确定性事实。
     */
    private DeterministicFactsResponse deterministicFacts;

    /**
     * Agent 预留结构。
     */
    private LearningSessionAgentPlaceholderResponse agentPlaceholder;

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

    public LearningSessionStateResponse getState() {
        return state;
    }

    public void setState(LearningSessionStateResponse state) {
        this.state = state;
    }

    public DiagnosisReportSummaryResponse getDiagnosisReport() {
        return diagnosisReport;
    }

    public void setDiagnosisReport(DiagnosisReportSummaryResponse diagnosisReport) {
        this.diagnosisReport = diagnosisReport;
    }

    public LearningPlanSummaryResponse getLearningPlan() {
        return learningPlan;
    }

    public void setLearningPlan(LearningPlanSummaryResponse learningPlan) {
        this.learningPlan = learningPlan;
    }

    public List<DiscussionTurnResponse> getDiscussionTurns() {
        return discussionTurns;
    }

    public void setDiscussionTurns(List<DiscussionTurnResponse> discussionTurns) {
        this.discussionTurns = discussionTurns;
    }

    public ProviderSummaryResponse getProviderSummary() {
        return providerSummary;
    }

    public void setProviderSummary(ProviderSummaryResponse providerSummary) {
        this.providerSummary = providerSummary;
    }

    public List<String> getFallbackStages() {
        return fallbackStages;
    }

    public void setFallbackStages(List<String> fallbackStages) {
        this.fallbackStages = fallbackStages;
    }

    public String getLastAiErrorSummary() {
        return lastAiErrorSummary;
    }

    public void setLastAiErrorSummary(String lastAiErrorSummary) {
        this.lastAiErrorSummary = lastAiErrorSummary;
    }

    public DeterministicFactsResponse getDeterministicFacts() {
        return deterministicFacts;
    }

    public void setDeterministicFacts(DeterministicFactsResponse deterministicFacts) {
        this.deterministicFacts = deterministicFacts;
    }

    public LearningSessionAgentPlaceholderResponse getAgentPlaceholder() {
        return agentPlaceholder;
    }

    public void setAgentPlaceholder(LearningSessionAgentPlaceholderResponse agentPlaceholder) {
        this.agentPlaceholder = agentPlaceholder;
    }
}
