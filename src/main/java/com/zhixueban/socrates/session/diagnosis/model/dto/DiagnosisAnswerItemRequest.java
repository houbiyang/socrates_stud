package com.zhixueban.socrates.session.diagnosis.model.dto;

/**
 * 诊断题单题作答请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisAnswerItemRequest {

    /**
     * 题目编码。
     */
    private String questionCode;

    /**
     * 学生选择的选项编码。
     */
    private String selectedOptionCode;

    public String getQuestionCode() {
        return questionCode;
    }

    public void setQuestionCode(String questionCode) {
        this.questionCode = questionCode;
    }

    public String getSelectedOptionCode() {
        return selectedOptionCode;
    }

    public void setSelectedOptionCode(String selectedOptionCode) {
        this.selectedOptionCode = selectedOptionCode;
    }
}
