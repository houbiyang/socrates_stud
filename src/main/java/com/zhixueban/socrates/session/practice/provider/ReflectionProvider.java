package com.zhixueban.socrates.session.practice.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

import java.util.List;

/**
 * 反思生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface ReflectionProvider {

    /**
     * 根据练习记录生成反思报告。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param resourceBundle 资源包
     * @param exerciseItems 练习题
     * @param exerciseRecords 练习记录
     * @return 结构化反思报告
     */
    StructuredReflectionReportResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                StructuredLearningPlanResponse learningPlan,
                                                StructuredDiscussionResultResponse discussionResult,
                                                StructuredResourceBundleResponse resourceBundle,
                                                List<StructuredExerciseItemResponse> exerciseItems,
                                                List<StructuredExerciseRecordResponse> exerciseRecords);
}
