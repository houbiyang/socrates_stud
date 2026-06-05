package com.zhixueban.socrates.ai.model;

/**
 * AI 对话请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class AiChatRequest {

    /**
     * 系统提示词。
     */
    private String systemPrompt;

    /**
     * 用户提示词。
     */
    private String userPrompt;

    /**
     * 采样温度。
     */
    private Double temperature;

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getUserPrompt() {
        return userPrompt;
    }

    public void setUserPrompt(String userPrompt) {
        this.userPrompt = userPrompt;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }
}
