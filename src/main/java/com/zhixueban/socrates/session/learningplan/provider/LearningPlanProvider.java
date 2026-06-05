package com.zhixueban.socrates.session.learningplan.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;

/**
 * 学习规划能力提供接口。
 *
 * <p>当前默认由规则化 Provider 实现，后续可替换为 LangChain4j 等 AI Provider。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public interface LearningPlanProvider {

    /**
     * 根据诊断结果生成学习规划。
     *
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化学习规划
     */
    StructuredLearningPlanResponse generate(StructuredDiagnosisResultResponse diagnosisResult);
}
