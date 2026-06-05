package com.zhixueban.socrates.session.discussion.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;

/**
 * 深度讨论能力提供接口。
 *
 * <p>当前默认由规则化 Provider 实现，后续可替换为真实 AI 讨论 Provider。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public interface DiscussionProvider {

    /**
     * 根据学习规划和诊断结果生成深度讨论。
     *
     * @param learningPlan 结构化学习规划
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化讨论结果
     */
    StructuredDiscussionResultResponse generate(StructuredLearningPlanResponse learningPlan,
                                                StructuredDiagnosisResultResponse diagnosisResult);
}
