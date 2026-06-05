package com.zhixueban.socrates.session.diagnosis.model.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 诊断题集合响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisQuestionSetResponse {

    /**
     * 学习会话主键。
     */
    private Long studySessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 目标知识点名称。
     */
    private String targetKnowledgePointName;

    /**
     * 题目列表。
     */
    private List<DiagnosisQuestionResponse> questions = new ArrayList<>();

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public String getTargetKnowledgePointName() {
        return targetKnowledgePointName;
    }

    public void setTargetKnowledgePointName(String targetKnowledgePointName) {
        this.targetKnowledgePointName = targetKnowledgePointName;
    }

    public List<DiagnosisQuestionResponse> getQuestions() {
        return questions;
    }

    public void setQuestions(List<DiagnosisQuestionResponse> questions) {
        this.questions = questions;
    }
}
