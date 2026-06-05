package com.zhixueban.socrates.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * AI 调用配置。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
@ConfigurationProperties(prefix = "app.ai")
public class AiProperties {

    /**
     * 是否启用 AI。
     */
    private boolean enabled;

    /**
     * 是否启用 AI 学习规划。
     */
    private boolean learningPlanEnabled;

    /**
     * 是否启用 AI 深度讨论。
     */
    private boolean discussionEnabled;

    /**
     * 是否启用 AI 资源生成。
     */
    private boolean resourceEnabled;

    /**
     * 是否启用 AI 资源审核。
     */
    private boolean resourceReviewEnabled;

    /**
     * 是否启用 AI 练习生成。
     */
    private boolean exerciseEnabled;

    /**
     * 是否启用 AI 反思生成。
     */
    private boolean reflectionEnabled;

    /**
     * 默认供应商。
     */
    private String provider = "deepseek";

    /**
     * 采样温度。
     */
    private Double temperature = 0.2D;

    /**
     * 超时时间，单位秒。
     */
    private Integer timeoutSeconds = 10;

    /**
     * 最大重试次数。
     */
    private Integer maxRetries = 1;

    /**
     * 是否允许失败回退。
     */
    private boolean fallbackEnabled = true;

    /**
     * DeepSeek 配置。
     */
    private ProviderProperties deepseek = new ProviderProperties();

    /**
     * Kimi 配置。
     */
    private ProviderProperties kimi = new ProviderProperties();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isLearningPlanEnabled() {
        return learningPlanEnabled;
    }

    public void setLearningPlanEnabled(boolean learningPlanEnabled) {
        this.learningPlanEnabled = learningPlanEnabled;
    }

    public boolean isDiscussionEnabled() {
        return discussionEnabled;
    }

    public void setDiscussionEnabled(boolean discussionEnabled) {
        this.discussionEnabled = discussionEnabled;
    }

    public boolean isResourceEnabled() {
        return resourceEnabled;
    }

    public void setResourceEnabled(boolean resourceEnabled) {
        this.resourceEnabled = resourceEnabled;
    }

    public boolean isResourceReviewEnabled() {
        return resourceReviewEnabled;
    }

    public void setResourceReviewEnabled(boolean resourceReviewEnabled) {
        this.resourceReviewEnabled = resourceReviewEnabled;
    }

    public boolean isExerciseEnabled() {
        return exerciseEnabled;
    }

    public void setExerciseEnabled(boolean exerciseEnabled) {
        this.exerciseEnabled = exerciseEnabled;
    }

    public boolean isReflectionEnabled() {
        return reflectionEnabled;
    }

    public void setReflectionEnabled(boolean reflectionEnabled) {
        this.reflectionEnabled = reflectionEnabled;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    public Integer getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(Integer maxRetries) {
        this.maxRetries = maxRetries;
    }

    public boolean isFallbackEnabled() {
        return fallbackEnabled;
    }

    public void setFallbackEnabled(boolean fallbackEnabled) {
        this.fallbackEnabled = fallbackEnabled;
    }

    public ProviderProperties getDeepseek() {
        return deepseek;
    }

    public void setDeepseek(ProviderProperties deepseek) {
        this.deepseek = deepseek;
    }

    public ProviderProperties getKimi() {
        return kimi;
    }

    public void setKimi(ProviderProperties kimi) {
        this.kimi = kimi;
    }

    /**
     * 单个 AI 供应商配置。
     *
     * @author Codex
     * @since 0.0.1
     */
    public static class ProviderProperties {

        /**
         * OpenAI-compatible Base URL。
         */
        private String baseUrl;

        /**
         * API Key。
         */
        private String apiKey;

        /**
         * 模型 ID。
         */
        private String model;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }
}
