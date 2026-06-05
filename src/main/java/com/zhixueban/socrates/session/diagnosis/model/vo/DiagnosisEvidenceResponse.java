package com.zhixueban.socrates.session.diagnosis.model.vo;

/**
 * 诊断证据响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisEvidenceResponse {

    /**
     * 题目编码。
     */
    private String questionCode;

    /**
     * 是否作答正确。
     */
    private Boolean correct;

    /**
     * 学生答案。
     */
    private String selectedOptionCode;

    /**
     * 正确答案。
     */
    private String correctOptionCode;

    /**
     * 证据说明。
     */
    private String evidenceSummary;

    public String getQuestionCode() {
        return questionCode;
    }

    public void setQuestionCode(String questionCode) {
        this.questionCode = questionCode;
    }

    public Boolean getCorrect() {
        return correct;
    }

    public void setCorrect(Boolean correct) {
        this.correct = correct;
    }

    public String getSelectedOptionCode() {
        return selectedOptionCode;
    }

    public void setSelectedOptionCode(String selectedOptionCode) {
        this.selectedOptionCode = selectedOptionCode;
    }

    public String getCorrectOptionCode() {
        return correctOptionCode;
    }

    public void setCorrectOptionCode(String correctOptionCode) {
        this.correctOptionCode = correctOptionCode;
    }

    public String getEvidenceSummary() {
        return evidenceSummary;
    }

    public void setEvidenceSummary(String evidenceSummary) {
        this.evidenceSummary = evidenceSummary;
    }
}
