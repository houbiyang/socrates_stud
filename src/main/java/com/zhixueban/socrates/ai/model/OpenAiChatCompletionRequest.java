package com.zhixueban.socrates.ai.model;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI-compatible Chat Completions 请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class OpenAiChatCompletionRequest {

    /**
     * 模型 ID。
     */
    private String model;

    /**
     * 消息列表。
     */
    private List<OpenAiChatMessage> messages = new ArrayList<>();

    /**
     * 采样温度。
     */
    private Double temperature;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<OpenAiChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<OpenAiChatMessage> messages) {
        this.messages = messages;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }
}
