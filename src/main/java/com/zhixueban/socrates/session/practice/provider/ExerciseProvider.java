package com.zhixueban.socrates.session.practice.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

import java.util.List;

/**
 * 练习生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface ExerciseProvider {

    /**
     * 生成练习题。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param resourceBundle 资源包
     * @return 结构化练习题列表
     */
    List<StructuredExerciseItemResponse> generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                  StructuredLearningPlanResponse learningPlan,
                                                  StructuredDiscussionResultResponse discussionResult,
                                                  StructuredResourceBundleResponse resourceBundle);
}
