package com.zhixueban.socrates.ai.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI-compatible Chat Completions 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class OpenAiChatCompletionResponse {

    /**
     * 候选结果。
     */
    private List<Choice> choices = new ArrayList<>();

    public List<Choice> getChoices() {
        return choices;
    }

    public void setChoices(List<Choice> choices) {
        this.choices = choices;
    }

    /**
     * 候选结果。
     *
     * @author Codex
     * @since 0.0.1
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Choice {

        /**
         * 消息。
         */
        private OpenAiChatMessage message;

        public OpenAiChatMessage getMessage() {
            return message;
        }

        public void setMessage(OpenAiChatMessage message) {
            this.message = message;
        }
    }
}
