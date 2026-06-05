package com.zhixueban.socrates.session.model.vo;

import java.util.Map;

/**
 * Provider 灰度观测摘要响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ProviderSummaryResponse {

    /**
     * 全局 AI 开关。
     */
    private Boolean aiEnabled;

    /**
     * 当前配置供应商。
     */
    private String currentProvider;

    /**
     * 诊断 Provider。
     */
    private String diagnosisProvider;

    /**
     * 学习规划 Provider。
     */
    private String learningPlanProvider;

    /**
     * 深度讨论 Provider。
     */
    private String discussionProvider;

    /**
     * 资源生成 Provider。
     */
    private String resourceProvider;

    /**
     * 资源审核 Provider。
     */
    private String resourceReviewProvider;

    /**
     * 练习生成 Provider。
     */
    private String exerciseProvider;

    /**
     * 反思生成 Provider。
     */
    private String reflectionProvider;

    /**
     * 各阶段 fallback 标记。
     */
    private Map<String, Boolean> fallbackFlags;

    /**
     * 各阶段 fallback 原因。
     */
    private Map<String, String> fallbackReasons;

    public Boolean getAiEnabled() {
        return aiEnabled;
    }

    public void setAiEnabled(Boolean aiEnabled) {
        this.aiEnabled = aiEnabled;
    }

    public String getCurrentProvider() {
        return currentProvider;
    }

    public void setCurrentProvider(String currentProvider) {
        this.currentProvider = currentProvider;
    }

    public String getDiagnosisProvider() {
        return diagnosisProvider;
    }

    public void setDiagnosisProvider(String diagnosisProvider) {
        this.diagnosisProvider = diagnosisProvider;
    }

    public String getLearningPlanProvider() {
        return learningPlanProvider;
    }

    public void setLearningPlanProvider(String learningPlanProvider) {
        this.learningPlanProvider = learningPlanProvider;
    }

    public String getDiscussionProvider() {
        return discussionProvider;
    }

    public void setDiscussionProvider(String discussionProvider) {
        this.discussionProvider = discussionProvider;
    }

    public String getResourceProvider() {
        return resourceProvider;
    }

    public void setResourceProvider(String resourceProvider) {
        this.resourceProvider = resourceProvider;
    }

    public String getResourceReviewProvider() {
        return resourceReviewProvider;
    }

    public void setResourceReviewProvider(String resourceReviewProvider) {
        this.resourceReviewProvider = resourceReviewProvider;
    }

    public String getExerciseProvider() {
        return exerciseProvider;
    }

    public void setExerciseProvider(String exerciseProvider) {
        this.exerciseProvider = exerciseProvider;
    }

    public String getReflectionProvider() {
        return reflectionProvider;
    }

    public void setReflectionProvider(String reflectionProvider) {
        this.reflectionProvider = reflectionProvider;
    }

    public Map<String, Boolean> getFallbackFlags() {
        return fallbackFlags;
    }

    public void setFallbackFlags(Map<String, Boolean> fallbackFlags) {
        this.fallbackFlags = fallbackFlags;
    }

    public Map<String, String> getFallbackReasons() {
        return fallbackReasons;
    }

    public void setFallbackReasons(Map<String, String> fallbackReasons) {
        this.fallbackReasons = fallbackReasons;
    }
}
