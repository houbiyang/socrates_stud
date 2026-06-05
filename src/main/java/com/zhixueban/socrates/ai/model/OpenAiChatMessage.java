package com.zhixueban.socrates.ai.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * OpenAI-compatible 消息。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenAiChatMessage {

    /**
     * 角色。
     */
    private String role;

    /**
     * 内容。
     */
    private String content;

    public OpenAiChatMessage() {
    }

    public OpenAiChatMessage(String role, String content) {
        this.role = role;
        this.content = content;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
