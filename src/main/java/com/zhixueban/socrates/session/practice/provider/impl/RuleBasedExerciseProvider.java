package com.zhixueban.socrates.session.practice.provider.impl;

import com.zhixueban.socrates.model.enums.ItemTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.ExerciseOptionResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.provider.ExerciseProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 基于规则的练习生成 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedExerciseProvider implements ExerciseProvider {

    /**
     * 生成练习题。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param resourceBundle 资源包
     * @return 结构化练习题列表
     */
    @Override
    public List<StructuredExerciseItemResponse> generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                         StructuredLearningPlanResponse learningPlan,
                                                         StructuredDiscussionResultResponse discussionResult,
                                                         StructuredResourceBundleResponse resourceBundle) {
        int itemCount = resolveItemCount(learningPlan, resourceBundle);
        List<StructuredExerciseItemResponse> items = new ArrayList<>();
        if (diagnosisResult.getMisconceptionTags() != null && !diagnosisResult.getMisconceptionTags().isEmpty()) {
            items.add(buildMisconceptionItem(diagnosisResult, resourceBundle, diagnosisResult.getMisconceptionTags().get(0)));
        }
        if (items.size() < itemCount) {
            items.add(buildForceAnalysisItem(diagnosisResult, discussionResult, resourceBundle));
        }
        if (items.size() < itemCount) {
            items.add(buildSecondLawItem(diagnosisResult, resourceBundle));
        }
        return items.stream().limit(itemCount).toList();
    }

    private StructuredExerciseItemResponse buildMisconceptionItem(StructuredDiagnosisResultResponse diagnosisResult,
                                                                  StructuredResourceBundleResponse resourceBundle,
                                                                  String misconceptionTag) {
        StructuredExerciseItemResponse item = buildBaseItem(diagnosisResult, resourceBundle, misconceptionTag);
        item.setQuestionStem("判断：物体速度向右时，加速度方向也一定向右。");
        item.setOptions(List.of(option("A", "正确"), option("B", "错误")));
        item.setCorrectAnswer("B");
        item.setExplanation("加速度方向由合力方向决定，不由速度方向直接决定。当前资源纠偏重点：" + resourceBundle.getMisconceptionCorrection());
        return item;
    }

    private StructuredExerciseItemResponse buildForceAnalysisItem(StructuredDiagnosisResultResponse diagnosisResult,
                                                                  StructuredDiscussionResultResponse discussionResult,
                                                                  StructuredResourceBundleResponse resourceBundle) {
        StructuredExerciseItemResponse item = buildBaseItem(diagnosisResult, resourceBundle, "NET_FORCE_OMISSION");
        item.setQuestionStem("水平面上 2kg 小车受到向右 6N 拉力和向左 2N 摩擦力，加速度大小是多少？");
        item.setOptions(List.of(option("A", "1 m/s^2"), option("B", "2 m/s^2"), option("C", "3 m/s^2"), option("D", "4 m/s^2")));
        item.setCorrectAnswer("B");
        item.setExplanation("先求合力 6N-2N=4N，再由 a=F/m=4/2=2 m/s^2。讨论结论：" + nullToBlank(discussionResult.getSynthesisConclusion()));
        return item;
    }

    private StructuredExerciseItemResponse buildSecondLawItem(StructuredDiagnosisResultResponse diagnosisResult,
                                                              StructuredResourceBundleResponse resourceBundle) {
        StructuredExerciseItemResponse item = buildBaseItem(diagnosisResult, resourceBundle, "MASS_ACCELERATION_RELATION_ERROR");
        item.setQuestionStem("同样 4N 合力分别作用在 1kg 和 2kg 物体上，哪个加速度更大？");
        item.setOptions(List.of(option("A", "1kg 物体"), option("B", "2kg 物体"), option("C", "一样大"), option("D", "无法判断")));
        item.setCorrectAnswer("A");
        item.setExplanation("合力一定时，a=F/m，质量越小加速度越大。资源难度：" + resourceBundle.getDifficultyLevel());
        return item;
    }

    private StructuredExerciseItemResponse buildBaseItem(StructuredDiagnosisResultResponse diagnosisResult,
                                                         StructuredResourceBundleResponse resourceBundle,
                                                         String misconceptionTarget) {
        StructuredExerciseItemResponse item = new StructuredExerciseItemResponse();
        item.setSessionId(resourceBundle.getSessionId());
        item.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
        item.setResourceBundleId(null);
        item.setQuestionType(ItemTypeEnum.CHOICE.name());
        item.setDifficultyLevel(resourceBundle.getDifficultyLevel());
        item.setMisconceptionTarget(misconceptionTarget);
        item.setCreatedAt(LocalDateTime.now());
        return item;
    }

    private int resolveItemCount(StructuredLearningPlanResponse learningPlan,
                                 StructuredResourceBundleResponse resourceBundle) {
        int plannedCount = learningPlan.getExercisePlan() == null || learningPlan.getExercisePlan().getItemCount() == null
                ? 1
                : learningPlan.getExercisePlan().getItemCount();
        int difficultyCount = switch (resourceBundle.getDifficultyLevel()) {
            case "BASIC" -> 1;
            case "STANDARD" -> 2;
            case "ADVANCED" -> 2;
            default -> 1;
        };
        return Math.max(1, Math.min(3, Math.max(plannedCount, difficultyCount)));
    }

    private ExerciseOptionResponse option(String optionCode,
                                          String optionText) {
        ExerciseOptionResponse option = new ExerciseOptionResponse();
        option.setOptionCode(optionCode);
        option.setOptionText(optionText);
        return option;
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
