package com.zhixueban.socrates.session.diagnosis.service;

import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionSetResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;

/**
 * 诊断流程服务。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface DiagnosisFlowService {

    /**
     * 获取诊断题。
     *
     * @param studySessionId 学习会话主键
     * @return 诊断题集合
     */
    DiagnosisQuestionSetResponse getQuestions(Long studySessionId);

    /**
     * 提交诊断答案。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 结构化诊断结果
     */
    StructuredDiagnosisResultResponse submitAnswers(Long studySessionId, DiagnosisAnswerSubmitRequest request);

    /**
     * 查询诊断结果。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化诊断结果
     */
    StructuredDiagnosisResultResponse getResult(Long studySessionId);
}
