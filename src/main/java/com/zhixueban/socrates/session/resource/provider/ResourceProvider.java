package com.zhixueban.socrates.session.resource.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

/**
 * 资源生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface ResourceProvider {

    /**
     * 根据诊断、规划和讨论生成资源包。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param retryCount 当前返工次数
     * @return 结构化资源包
     */
    StructuredResourceBundleResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                              StructuredLearningPlanResponse learningPlan,
                                              StructuredDiscussionResultResponse discussionResult,
                                              Integer retryCount);
}
