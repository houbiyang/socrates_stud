package com.zhixueban.socrates.session.diagnosis.model.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 诊断题响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisQuestionResponse {

    /**
     * 题目编码。
     */
    private String questionCode;

    /**
     * 题干内容。
     */
    private String questionText;

    /**
     * 关联知识点主键。
     */
    private Long knowledgePointId;

    /**
     * 题目关注能力点。
     */
    private String focusAbility;

    /**
     * 题目选项。
     */
    private List<DiagnosisQuestionOptionResponse> options = new ArrayList<>();

    public String getQuestionCode() {
        return questionCode;
    }

    public void setQuestionCode(String questionCode) {
        this.questionCode = questionCode;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public Long getKnowledgePointId() {
        return knowledgePointId;
    }

    public void setKnowledgePointId(Long knowledgePointId) {
        this.knowledgePointId = knowledgePointId;
    }

    public String getFocusAbility() {
        return focusAbility;
    }

    public void setFocusAbility(String focusAbility) {
        this.focusAbility = focusAbility;
    }

    public List<DiagnosisQuestionOptionResponse> getOptions() {
        return options;
    }

    public void setOptions(List<DiagnosisQuestionOptionResponse> options) {
        this.options = options;
    }
}
