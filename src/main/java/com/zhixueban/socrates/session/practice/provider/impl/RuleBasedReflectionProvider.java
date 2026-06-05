package com.zhixueban.socrates.session.practice.provider.impl;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.provider.ReflectionProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 基于规则的反思生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedReflectionProvider implements ReflectionProvider {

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
    @Override
    public StructuredReflectionReportResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                       StructuredLearningPlanResponse learningPlan,
                                                       StructuredDiscussionResultResponse discussionResult,
                                                       StructuredResourceBundleResponse resourceBundle,
                                                       List<StructuredExerciseItemResponse> exerciseItems,
                                                       List<StructuredExerciseRecordResponse> exerciseRecords) {
        if (exerciseRecords == null || exerciseRecords.isEmpty()) {
            throw new IllegalStateException("缺少练习记录，不能生成最终反思报告");
        }
        double oldMastery = diagnosisResult.getMastery() == null ? 0D : diagnosisResult.getMastery();
        double accuracy = calculateAccuracy(exerciseRecords);
        double masteryAfter = calculateMasteryAfter(oldMastery, accuracy, exerciseRecords);
        Set<String> corrected = new LinkedHashSet<>();
        Set<String> remaining = new LinkedHashSet<>();
        for (StructuredExerciseRecordResponse record : exerciseRecords) {
            if (record.getMisconceptionHit() == null || record.getMisconceptionHit().isBlank()) {
                continue;
            }
            if (Boolean.TRUE.equals(record.getCorrect())) {
                corrected.add(record.getMisconceptionHit());
            } else {
                remaining.add(record.getMisconceptionHit());
            }
        }
        StructuredReflectionReportResponse response = new StructuredReflectionReportResponse();
        response.setSessionId(resourceBundle.getSessionId());
        response.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
        response.setMasteryBefore(oldMastery);
        response.setMasteryAfter(masteryAfter);
        response.setExerciseAccuracy(accuracy);
        response.setCorrectedMisconceptions(new ArrayList<>(corrected));
        response.setRemainingMisconceptions(new ArrayList<>(remaining));
        response.setLearningSummary(buildLearningSummary(oldMastery, masteryAfter, accuracy, discussionResult, resourceBundle));
        response.setReflectionQuestions(buildReflectionQuestions(remaining));
        response.setNextStepSuggestion(buildNextStepSuggestion(remaining, masteryAfter));
        response.setCreatedAt(LocalDateTime.now());
        return response;
    }

    private double calculateAccuracy(List<StructuredExerciseRecordResponse> exerciseRecords) {
        long correctCount = exerciseRecords.stream().filter(record -> Boolean.TRUE.equals(record.getCorrect())).count();
        return round((double) correctCount / exerciseRecords.size());
    }

    private double calculateMasteryAfter(double oldMastery,
                                         double accuracy,
                                         List<StructuredExerciseRecordResponse> exerciseRecords) {
        double masteryAfter = 0.6D * oldMastery + 0.4D * accuracy;
        boolean anyCoreCorrect = exerciseRecords.stream()
                .anyMatch(record -> record.getMisconceptionHit() != null && Boolean.TRUE.equals(record.getCorrect()));
        boolean anyCoreWrong = exerciseRecords.stream()
                .anyMatch(record -> record.getMisconceptionHit() != null && !Boolean.TRUE.equals(record.getCorrect()));
        if (anyCoreCorrect) {
            masteryAfter += 0.05D;
        }
        if (anyCoreWrong) {
            masteryAfter -= 0.05D;
        }
        return round(Math.max(0D, Math.min(1D, masteryAfter)));
    }

    private String buildLearningSummary(double oldMastery,
                                        double masteryAfter,
                                        double accuracy,
                                        StructuredDiscussionResultResponse discussionResult,
                                        StructuredResourceBundleResponse resourceBundle) {
        String changeSummary = masteryAfter > oldMastery ? "掌握度有所提升" : "掌握度仍需巩固";
        return changeSummary + "，本次练习正确率为 " + accuracy
                + "。资源包重点为：" + resourceBundle.getTitle()
                + "。讨论结论参考：" + nullToBlank(discussionResult.getSynthesisConclusion());
    }

    private List<String> buildReflectionQuestions(Set<String> remaining) {
        List<String> questions = new ArrayList<>();
        questions.add("我在判断加速度方向时，是否先确定了合力方向？");
        if (!remaining.isEmpty()) {
            questions.add("剩余误区 " + remaining + " 对应的错误步骤出现在受力分析、合力计算还是代入 F=ma？");
        }
        questions.add("下一次遇到牛顿第二定律题，我会先写出哪三个步骤？");
        return questions.stream().limit(3).toList();
    }

    private String buildNextStepSuggestion(Set<String> remaining,
                                           double masteryAfter) {
        if (!remaining.isEmpty()) {
            return "继续针对剩余误区完成同类辨析题，并强制写出受力分析到合力再到加速度的步骤。";
        }
        if (masteryAfter >= 0.8D) {
            return "进入含摩擦、斜面或多力情境的进阶练习。";
        }
        return "继续做 2 到 3 道基础巩固题，重点保持求合力后再代入 F=ma。";
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
