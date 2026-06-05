package com.zhixueban.socrates.session.practice.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 练习题选项响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ExerciseOptionResponse {

    /**
     * 选项编码。
     */
    private String optionCode;

    /**
     * 选项内容。
     */
    private String optionText;

    public String getOptionCode() {
        return optionCode;
    }

    public void setOptionCode(String optionCode) {
        this.optionCode = optionCode;
    }

    public String getOptionText() {
        return optionText;
    }

    public void setOptionText(String optionText) {
        this.optionText = optionText;
    }
}
