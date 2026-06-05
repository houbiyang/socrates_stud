package com.zhixueban.socrates.session.learningplan.provider.impl;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.LearningPlanProvider;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于规则的学习规划 Provider。
 *
 * <p>当前围绕牛顿第二定律，根据掌握度、前序缺口和误区标签生成最小规划。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedLearningPlanProvider implements LearningPlanProvider {

    /**
     * 根据诊断结果生成学习规划。
     *
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化学习规划
     */
    @Override
    public StructuredLearningPlanResponse generate(StructuredDiagnosisResultResponse diagnosisResult) {
        StructuredLearningPlanResponse response = new StructuredLearningPlanResponse();
        response.setSessionId(diagnosisResult.getStudySessionId());
        response.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
        response.setPathType(resolvePathType(diagnosisResult));
        response.setNeedDiscussion(resolveNeedDiscussion(diagnosisResult));
        response.setPrerequisiteRepairItems(buildRepairItems(diagnosisResult));
        response.setDiscussionFocus(buildDiscussionFocus(diagnosisResult));
        response.setResourceRequirements(buildResourceRequirements(diagnosisResult, response.getPathType()));
        response.setExercisePlan(buildExercisePlan(diagnosisResult));
        response.setEstimatedMinutes(resolveEstimatedMinutes(diagnosisResult));
        response.setSessionGoal(buildSessionGoal(diagnosisResult, response.getPathType()));
        response.setPlanningReason(buildPlanningReason(diagnosisResult, response));
        return response;
    }

    private String resolvePathType(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = resolveMastery(diagnosisResult);
        if (mastery < 0.35D) {
            return "PREREQUISITE_REPAIR";
        }
        if (mastery <= 0.8D && hasMisconceptions(diagnosisResult)) {
            return "MISCONCEPTION_DISCUSSION";
        }
        return "ADVANCED_PRACTICE";
    }

    private Boolean resolveNeedDiscussion(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = resolveMastery(diagnosisResult);
        return mastery >= 0.35D && mastery <= 0.8D && hasMisconceptions(diagnosisResult);
    }

    private List<String> buildRepairItems(StructuredDiagnosisResultResponse diagnosisResult) {
        Set<String> repairItems = new LinkedHashSet<>();
        if (diagnosisResult.getPrerequisiteGaps() != null) {
            repairItems.addAll(diagnosisResult.getPrerequisiteGaps());
        }
        if (hasTag(diagnosisResult, "NET_FORCE_OMISSION")) {
            repairItems.add("受力分析完整性检查");
        }
        if (hasTag(diagnosisResult, "MASS_ACCELERATION_RELATION_ERROR")) {
            repairItems.add("F=ma 中质量与加速度比例关系");
        }
        if (hasTag(diagnosisResult, "FORCE_ACCELERATION_DIRECTION_CONFUSION")) {
            repairItems.add("速度方向与加速度方向区分");
        }
        return new ArrayList<>(repairItems);
    }

    private List<String> buildDiscussionFocus(StructuredDiagnosisResultResponse diagnosisResult) {
        List<String> discussionFocus = new ArrayList<>();
        if (hasTag(diagnosisResult, "NET_FORCE_OMISSION")) {
            discussionFocus.add("为什么必须先求合力再使用 F=ma");
        }
        if (hasTag(diagnosisResult, "MASS_ACCELERATION_RELATION_ERROR")) {
            discussionFocus.add("同一合力下质量越大加速度越小的原因");
        }
        if (hasTag(diagnosisResult, "FORCE_ACCELERATION_DIRECTION_CONFUSION")) {
            discussionFocus.add("加速度方向为什么由合力方向决定而不是由速度方向决定");
        }
        if (discussionFocus.isEmpty() && resolveMastery(diagnosisResult) > 0.8D) {
            discussionFocus.add("进阶讨论：非恒力场景下如何动态判断加速度");
        }
        return discussionFocus;
    }

    private List<String> buildResourceRequirements(StructuredDiagnosisResultResponse diagnosisResult,
                                                   String pathType) {
        List<String> requirements = new ArrayList<>();
        if ("PREREQUISITE_REPAIR".equals(pathType)) {
            requirements.add("受力分析步骤卡片");
            requirements.add("合力计算示例讲解");
        }
        if ("MISCONCEPTION_DISCUSSION".equals(pathType)) {
            requirements.add("牛顿第二定律误区对比材料");
            requirements.add("合力方向与加速度方向图示");
        }
        if ("ADVANCED_PRACTICE".equals(pathType)) {
            requirements.add("牛顿第二定律进阶应用题组");
        }
        if (hasTag(diagnosisResult, "MASS_ACCELERATION_RELATION_ERROR")) {
            requirements.add("质量变化对加速度影响的对比例题");
        }
        if (hasTag(diagnosisResult, "FORCE_ACCELERATION_DIRECTION_CONFUSION")) {
            requirements.add("速度方向与加速度方向辨析图");
        }
        return requirements;
    }

    private LearningPlanExercisePlanResponse buildExercisePlan(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = resolveMastery(diagnosisResult);
        LearningPlanExercisePlanResponse response = new LearningPlanExercisePlanResponse();
        if (mastery < 0.35D) {
            response.setItemCount(4);
            response.setDifficultyLevel("BASIC");
            response.setPracticeGoal("先巩固受力分析和合力计算");
            return response;
        }
        if (mastery <= 0.8D) {
            response.setItemCount(5);
            response.setDifficultyLevel("MEDIUM");
            response.setPracticeGoal("围绕误区进行纠偏巩固");
            return response;
        }
        response.setItemCount(3);
        response.setDifficultyLevel("ADVANCED");
        response.setPracticeGoal("通过进阶题检查迁移应用能力");
        return response;
    }

    private Integer resolveEstimatedMinutes(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = resolveMastery(diagnosisResult);
        if (mastery < 0.35D) {
            return 35;
        }
        if (mastery <= 0.8D) {
            return 30;
        }
        return 20;
    }

    private String buildSessionGoal(StructuredDiagnosisResultResponse diagnosisResult,
                                    String pathType) {
        if ("PREREQUISITE_REPAIR".equals(pathType)) {
            return "先补齐牛顿第二定律所需的受力分析与合力计算基础";
        }
        if ("MISCONCEPTION_DISCUSSION".equals(pathType)) {
            return "围绕牛顿第二定律误区完成一次结构化深度讨论";
        }
        return "在已基本掌握牛顿第二定律的基础上完成进阶应用巩固";
    }

    private String buildPlanningReason(StructuredDiagnosisResultResponse diagnosisResult,
                                       StructuredLearningPlanResponse learningPlan) {
        return "诊断掌握度为 " + resolveMastery(diagnosisResult)
                + "，误区标签为 " + diagnosisResult.getMisconceptionTags()
                + "，因此选择路径 " + learningPlan.getPathType();
    }

    private boolean hasMisconceptions(StructuredDiagnosisResultResponse diagnosisResult) {
        return diagnosisResult.getMisconceptionTags() != null && !diagnosisResult.getMisconceptionTags().isEmpty();
    }

    private boolean hasTag(StructuredDiagnosisResultResponse diagnosisResult, String tag) {
        return diagnosisResult.getMisconceptionTags() != null && diagnosisResult.getMisconceptionTags().contains(tag);
    }

    private double resolveMastery(StructuredDiagnosisResultResponse diagnosisResult) {
        return diagnosisResult.getMastery() == null ? 0D : diagnosisResult.getMastery();
    }
}
