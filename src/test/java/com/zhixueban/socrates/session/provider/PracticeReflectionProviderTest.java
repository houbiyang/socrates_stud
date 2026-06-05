package com.zhixueban.socrates.session.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.provider.impl.RuleBasedExerciseProvider;
import com.zhixueban.socrates.session.practice.provider.impl.RuleBasedReflectionProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 练习与反思规则 Provider 回归测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class PracticeReflectionProviderTest {

    private final RuleBasedExerciseProvider exerciseProvider = new RuleBasedExerciseProvider();

    private final RuleBasedReflectionProvider reflectionProvider = new RuleBasedReflectionProvider();

    /**
     * 练习题应依赖资源包和诊断误区生成。
     */
    @Test
    void exerciseItemsShouldDependOnResourceBundleAndMisconceptionTags() {
        StructuredDiagnosisResultResponse diagnosisResult = diagnosis();
        StructuredResourceBundleResponse resourceBundle = resourceBundle();

        List<StructuredExerciseItemResponse> items = exerciseProvider.generate(
                diagnosisResult,
                learningPlan(),
                discussionResult(),
                resourceBundle
        );

        assertEquals(3, items.size());
        assertEquals(resourceBundle.getSessionId(), items.get(0).getSessionId());
        assertEquals("FORCE_ACCELERATION_DIRECTION_CONFUSION", items.get(0).getMisconceptionTarget());
        assertTrue(items.get(0).getExplanation().contains(resourceBundle.getMisconceptionCorrection()));
    }

    /**
     * 反思报告必须依赖真实练习记录，不能跳过练习直接生成。
     */
    @Test
    void reflectionShouldRequireExerciseRecords() {
        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> reflectionProvider.generate(
                diagnosis(),
                learningPlan(),
                discussionResult(),
                resourceBundle(),
                exerciseItems(),
                List.of()
        ));

        assertEquals("缺少练习记录，不能生成最终反思报告", exception.getMessage());
    }

    /**
     * 掌握度更新应由练习正确率和误区命中情况共同决定。
     */
    @Test
    void reflectionShouldCalculateMasteryAfterByExerciseRecords() {
        StructuredReflectionReportResponse allCorrect = reflectionProvider.generate(
                diagnosis(),
                learningPlan(),
                discussionResult(),
                resourceBundle(),
                exerciseItems(),
                List.of(
                        record(true, "FORCE_ACCELERATION_DIRECTION_CONFUSION"),
                        record(true, null),
                        record(true, null)
                )
        );
        StructuredReflectionReportResponse withWrongCore = reflectionProvider.generate(
                diagnosis(),
                learningPlan(),
                discussionResult(),
                resourceBundle(),
                exerciseItems(),
                List.of(
                        record(false, "FORCE_ACCELERATION_DIRECTION_CONFUSION"),
                        record(true, null),
                        record(true, null)
                )
        );

        assertEquals(1D, allCorrect.getExerciseAccuracy());
        assertEquals(0.85D, allCorrect.getMasteryAfter());
        assertEquals(0.67D, withWrongCore.getExerciseAccuracy());
        assertEquals(0.62D, withWrongCore.getMasteryAfter());
        assertTrue(withWrongCore.getRemainingMisconceptions().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    private StructuredDiagnosisResultResponse diagnosis() {
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(200L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(0.67D);
        response.setConfidence(0.83D);
        response.setPrerequisiteGaps(List.of("合力方向判断"));
        response.setMisconceptionTags(List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        response.setNeedDiscussion(true);
        response.setSummary("存在加速度方向误区");
        return response;
    }

    private StructuredLearningPlanResponse learningPlan() {
        LearningPlanExercisePlanResponse exercisePlan = new LearningPlanExercisePlanResponse();
        exercisePlan.setItemCount(5);
        exercisePlan.setDifficultyLevel("MEDIUM");
        exercisePlan.setPracticeGoal("围绕误区进行纠偏巩固");

        StructuredLearningPlanResponse response = new StructuredLearningPlanResponse();
        response.setSessionId(200L);
        response.setTargetKnowledgePointId(1L);
        response.setPathType("MISCONCEPTION_DISCUSSION");
        response.setResourceRequirements(List.of("牛顿第二定律误区对比材料"));
        response.setExercisePlan(exercisePlan);
        response.setNeedDiscussion(true);
        return response;
    }

    private StructuredDiscussionResultResponse discussionResult() {
        StructuredDiscussionResultResponse response = new StructuredDiscussionResultResponse();
        response.setSessionId(200L);
        response.setTargetKnowledgePointId(1L);
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定而不是由速度方向决定"));
        response.setSynthesisConclusion("先做完整受力分析，再确定合力，最后用 F=ma 判断加速度。");
        response.setNextAction("基于综合结论生成针对性资源包");
        return response;
    }

    private StructuredResourceBundleResponse resourceBundle() {
        StructuredResourceBundleResponse response = new StructuredResourceBundleResponse();
        response.setSessionId(200L);
        response.setTargetKnowledgePointId(1L);
        response.setTitle("牛顿第二定律针对性资源包");
        response.setMisconceptionCorrection("针对误区 FORCE_ACCELERATION_DIRECTION_CONFUSION：不要把速度方向当加速度方向。");
        response.setDifficultyLevel("STANDARD");
        return response;
    }

    private List<StructuredExerciseItemResponse> exerciseItems() {
        return exerciseProvider.generate(diagnosis(), learningPlan(), discussionResult(), resourceBundle());
    }

    private StructuredExerciseRecordResponse record(boolean correct,
                                                    String misconceptionHit) {
        StructuredExerciseRecordResponse response = new StructuredExerciseRecordResponse();
        response.setSessionId(200L);
        response.setExerciseItemId(1L);
        response.setSubmittedAnswer(correct ? "B" : "A");
        response.setCorrectAnswer("B");
        response.setCorrect(correct);
        response.setScore(correct ? 1D : 0D);
        response.setMisconceptionHit(misconceptionHit);
        return response;
    }
}
