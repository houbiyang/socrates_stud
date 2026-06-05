package com.zhixueban.socrates.session.diagnosis.model.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 诊断答案提交请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisAnswerSubmitRequest {

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 题目答案列表。
     */
    private List<DiagnosisAnswerItemRequest> answers = new ArrayList<>();

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public List<DiagnosisAnswerItemRequest> getAnswers() {
        return answers;
    }

    public void setAnswers(List<DiagnosisAnswerItemRequest> answers) {
        this.answers = answers;
    }
}
