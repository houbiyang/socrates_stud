package com.zhixueban.socrates.session.resource.provider.impl;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceReviewProvider;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于规则的资源审核 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedResourceReviewProvider implements ResourceReviewProvider {

    /**
     * 审核资源包。
     *
     * @param resourceBundle 资源包
     * @param diagnosisResult 诊断结果
     * @param discussionResult 讨论结果
     * @return 审核结果
     */
    @Override
    public ResourceReviewResultResponse review(StructuredResourceBundleResponse resourceBundle,
                                               StructuredDiagnosisResultResponse diagnosisResult,
                                               StructuredDiscussionResultResponse discussionResult) {
        List<String> issues = new ArrayList<>();
        if (resourceBundle.getSessionId() == null) {
            issues.add("缺少 sessionId");
        }
        if (resourceBundle.getTargetKnowledgePointId() == null) {
            issues.add("缺少 targetKnowledgePointId");
        }
        if (resourceBundle.getExplanation() == null || resourceBundle.getExplanation().isBlank()) {
            issues.add("explanation 不能为空");
        }
        if (diagnosisResult.getMisconceptionTags() != null
                && !diagnosisResult.getMisconceptionTags().isEmpty()
                && (resourceBundle.getMisconceptionCorrection() == null || resourceBundle.getMisconceptionCorrection().isBlank())) {
            issues.add("存在误区标签时 misconceptionCorrection 不能为空");
        }
        if (discussionResult != null
                && discussionResult.getSynthesisConclusion() != null
                && !discussionResult.getSynthesisConclusion().isBlank()
                && (resourceBundle.getDiscussionSummary() == null || resourceBundle.getDiscussionSummary().isBlank())) {
            issues.add("存在讨论综合结论时 discussionSummary 不能为空");
        }
        if (!resolveExpectedDifficulty(diagnosisResult).equals(resourceBundle.getDifficultyLevel())) {
            issues.add("difficultyLevel 与 mastery 区间不匹配");
        }

        ResourceReviewResultResponse response = new ResourceReviewResultResponse();
        response.setPassed(issues.isEmpty());
        response.setIssues(issues);
        response.setRetryCount(resourceBundle.getRetryCount());
        response.setReviewedAt(LocalDateTime.now());
        return response;
    }

    private String resolveExpectedDifficulty(StructuredDiagnosisResultResponse diagnosisResult) {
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
