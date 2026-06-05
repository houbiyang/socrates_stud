package com.zhixueban.socrates.session.diagnosis.provider;

import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionSetResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;

/**
 * 诊断能力提供接口。
 *
 * <p>当前由规则实现提供最小诊断能力，后续可替换为真实 AI 诊断实现。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public interface DiagnosisProvider {

    /**
     * 获取诊断题。
     *
     * @param studySessionId 学习会话主键
     * @param targetKnowledgePointId 目标知识点主键
     * @return 诊断题集合
     */
    DiagnosisQuestionSetResponse getQuestions(Long studySessionId, Long targetKnowledgePointId);

    /**
     * 评估诊断答案。
     *
     * @param studySessionId 学习会话主键
     * @param targetKnowledgePointId 目标知识点主键
     * @param request 提交请求
     * @return 结构化诊断结果
     */
    StructuredDiagnosisResultResponse evaluate(Long studySessionId,
                                               Long targetKnowledgePointId,
                                               DiagnosisAnswerSubmitRequest request);
}
