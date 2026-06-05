package com.zhixueban.socrates.session.resource.provider.impl;

import com.zhixueban.socrates.model.enums.ResourceBundleTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceProvider;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 基于规则的资源生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedResourceProvider implements ResourceProvider {

    /**
     * 根据诊断、规划和讨论生成资源包。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param retryCount 当前返工次数
     * @return 结构化资源包
     */
    @Override
    public StructuredResourceBundleResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                     StructuredLearningPlanResponse learningPlan,
                                                     StructuredDiscussionResultResponse discussionResult,
                                                     Integer retryCount) {
        StructuredResourceBundleResponse response = new StructuredResourceBundleResponse();
        response.setSessionId(diagnosisResult.getStudySessionId());
        response.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
        response.setTitle("牛顿第二定律针对性资源包：" + resolvePrimaryRequirement(learningPlan));
        response.setResourceType(resolveResourceType(learningPlan));
        response.setDifficultyLevel(resolveDifficultyLevel(diagnosisResult));
        response.setExplanation(buildExplanation(learningPlan, diagnosisResult));
        response.setConceptMap(buildConceptMap());
        response.setMisconceptionCorrection(buildMisconceptionCorrection(diagnosisResult));
        response.setDiscussionSummary(discussionResult == null ? "" : discussionResult.getSynthesisConclusion());
        response.setReviewStatus("PENDING");
        response.setRetryCount(retryCount == null ? 0 : retryCount);
        response.setCreatedAt(LocalDateTime.now());
        return response;
    }

    private String buildExplanation(StructuredLearningPlanResponse learningPlan,
                                    StructuredDiagnosisResultResponse diagnosisResult) {
        String explanation = "本资源围绕牛顿第二定律展开：先完成受力分析，再确定合力，最后用 F=ma 判断加速度。";
        if (learningPlan.getResourceRequirements() != null
                && learningPlan.getResourceRequirements().stream().anyMatch(item -> item.contains("生活类比讲解"))) {
            explanation += " 可以把合力类比为多人同时推车时的净推动效果，质量越大，同样净推动带来的加速度越小。";
        }
        if (learningPlan.getResourceRequirements() != null
                && learningPlan.getResourceRequirements().stream().anyMatch(item -> item.contains("辨析题"))) {
            explanation += " 本轮先生成辨析说明：速度方向不等于加速度方向，合力方向才决定加速度方向。";
        }
        explanation += " 当前诊断掌握度为 " + diagnosisResult.getMastery() + "。";
        return explanation;
    }

    private String buildConceptMap() {
        return "受力分析 -> 合力 -> F=ma -> 加速度大小与方向 -> 误区纠偏";
    }

    private String buildMisconceptionCorrection(StructuredDiagnosisResultResponse diagnosisResult) {
        List<String> tags = diagnosisResult.getMisconceptionTags();
        if (tags == null || tags.isEmpty()) {
            return "";
        }
        return "针对误区 " + tags + "：不要把单个力直接当合力，不要把速度方向当加速度方向，质量变化会影响同一合力下的加速度大小。";
    }

    private String resolvePrimaryRequirement(StructuredLearningPlanResponse learningPlan) {
        if (learningPlan.getResourceRequirements() == null || learningPlan.getResourceRequirements().isEmpty()) {
            return "牛顿第二定律概念辨析";
        }
        return learningPlan.getResourceRequirements().get(0);
    }

    private String resolveResourceType(StructuredLearningPlanResponse learningPlan) {
        if (learningPlan.getResourceRequirements() != null
                && learningPlan.getResourceRequirements().stream().anyMatch(item -> item.contains("题"))) {
            return ResourceBundleTypeEnum.PRACTICE_SET.name();
        }
        if (learningPlan.getResourceRequirements() != null
                && learningPlan.getResourceRequirements().stream().anyMatch(item -> item.contains("讲解") || item.contains("材料"))) {
            return ResourceBundleTypeEnum.EXPLANATION_NOTE.name();
        }
        return ResourceBundleTypeEnum.DISCUSSION_SUMMARY.name();
    }

    private String resolveDifficultyLevel(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = diagnosisResult.getMastery() == null ? 0D : diagnosisResult.getMastery();
        if (mastery < 0.35D) {
            return "BASIC";
        }
        if (mastery <= 0.8D) {
            return "STANDARD";
        }
        return "ADVANCED";
    }
}
