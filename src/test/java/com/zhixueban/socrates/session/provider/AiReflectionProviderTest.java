package com.zhixueban.socrates.session.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.impl.OpenAiCompatibleAiChatClient;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.ExerciseOptionResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.provider.impl.AiReflectionProvider;
import com.zhixueban.socrates.session.practice.provider.impl.RuleBasedReflectionProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 反思报告 Provider 回退规则测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class AiReflectionProviderTest {

    /**
     * AI_ENABLED=false 时必须稳定使用规则化反思生成。
     */
    @Test
    void disabledAiShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiReflectionProvider provider = newProvider(false, true, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(0.62D, response.getMasteryAfter());
        assertTrue(response.getLearningSummary().contains("本次练习正确率"));
    }

    /**
     * AI_REFLECTION_ENABLED=false 时必须稳定使用规则化反思生成。
     */
    @Test
    void disabledAiReflectionShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiReflectionProvider provider = newProvider(true, false, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(0.67D, response.getExerciseAccuracy());
        assertTrue(response.getRemainingMisconceptions().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    /**
     * AI 反思启用但没有 API Key 时必须回退规则化反思生成。
     */
    @Test
    void enabledAiReflectionWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = aiProperties(true, true);
        AiReflectionProvider provider = new AiReflectionProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedReflectionProvider(),
                new ObjectMapper()
        );

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(0.62D, response.getMasteryAfter());
        assertTrue(response.getNextStepSuggestion().contains("继续针对剩余误区"));
    }

    /**
     * 没有练习记录时不能生成最终反思报告，即使 AI 已启用也必须阻断。
     */
    @Test
    void emptyExerciseRecordsShouldNotGenerateReflectionReport() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        AiReflectionProvider provider = newProvider(true, true, aiChatClient);

        IllegalStateException exception = assertThrows(IllegalStateException.class, () -> provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), List.of()
        ));

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals("缺少练习记录，不能生成最终反思报告", exception.getMessage());
    }

    /**
     * AI 返回合法反思 JSON 时应使用 AI 表达字段，但事实字段必须由确定性结果覆盖。
     */
    @Test
    void enabledAiReflectionValidJsonShouldUseAiTextAndKeepDeterministicFacts() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "masteryBefore": 0.1,
                  "masteryAfter": 0.99,
                  "correctedMisconceptions": ["AI_SHOULD_NOT_OVERRIDE"],
                  "remainingMisconceptions": [],
                  "learningSummary": "AI 反思：学生在第 1 题把速度方向当作加速度方向，说明仍需先写合力方向再判断加速度。",
                  "reflectionQuestions": [
                    "我是否每次都先求合力再判断加速度？",
                    "错误答案 A 暴露了哪个受力分析步骤？"
                  ],
                  "nextStepSuggestion": "继续完成同类单选纠偏题，并在每题旁写出合力方向。",
                  "exerciseAccuracy": 1.0,
                  "createdAt": null
                }
                """);
        AiReflectionProvider provider = newProvider(true, true, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(0.67D, response.getMasteryBefore());
        assertEquals(0.62D, response.getMasteryAfter());
        assertEquals(0.67D, response.getExerciseAccuracy());
        assertTrue(response.getRemainingMisconceptions().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        assertTrue(response.getLearningSummary().contains("AI 反思"));
        assertTrue(aiChatClient.getLastRequest().getSystemPrompt().contains("不能生成 exercise_record"));
        assertTrue(aiChatClient.getLastRequest().getUserPrompt().contains("学生提交答案与判题结果 JSON"));
    }

    /**
     * AI 返回 Markdown 包裹 JSON 时应提取 JSON 并使用 AI 表达字段。
     */
    @Test
    void enabledAiReflectionMarkdownJsonShouldUseAiTextAndKeepDeterministicFacts() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                反思报告如下：
                ```json
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "masteryBefore": 0.67,
                  "masteryAfter": 0.62,
                  "correctedMisconceptions": [],
                  "remainingMisconceptions": ["FORCE_ACCELERATION_DIRECTION_CONFUSION"],
                  "learningSummary": "AI Markdown 反思：本次练习暴露了合力方向与加速度方向的混淆。",
                  "reflectionQuestions": [
                    "我是否先判断合力方向？"
                  ],
                  "nextStepSuggestion": "继续完成合力方向判断练习。",
                  "exerciseAccuracy": 0.67,
                  "createdAt": null
                }
                ```
                """);
        AiReflectionProvider provider = newProvider(true, true, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(0.62D, response.getMasteryAfter());
        assertEquals(0.67D, response.getExerciseAccuracy());
        assertTrue(response.getLearningSummary().contains("AI Markdown 反思"));
    }

    /**
     * AI 返回缺字段 JSON 时必须回退规则化反思生成。
     */
    @Test
    void enabledAiReflectionMissingFieldJsonShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "learningSummary": "缺少掌握度和正确率字段"
                }
                """);
        AiReflectionProvider provider = newProvider(true, true, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(0.62D, response.getMasteryAfter());
        assertTrue(response.getNextStepSuggestion().contains("剩余误区"));
    }

    /**
     * AI 调用失败时必须回退规则化反思生成。
     */
    @Test
    void enabledAiReflectionFailureShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiReflectionProvider provider = newProvider(true, true, aiChatClient);

        StructuredReflectionReportResponse response = provider.generate(
                diagnosis(), learningPlan(), discussion(), resourceBundle(), exerciseItems(), exerciseRecords());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(0.62D, response.getMasteryAfter());
        assertTrue(response.getRemainingMisconceptions().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    private AiReflectionProvider newProvider(boolean enabled,
                                             boolean reflectionEnabled,
                                             CountingAiChatClient aiChatClient) {
        return new AiReflectionProvider(
                aiProperties(enabled, reflectionEnabled),
                aiChatClient,
                new RuleBasedReflectionProvider(),
                new ObjectMapper()
        );
    }

    private AiProperties aiProperties(boolean enabled,
                                      boolean reflectionEnabled) {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(enabled);
        aiProperties.setReflectionEnabled(reflectionEnabled);
        aiProperties.setProvider("deepseek");
        aiProperties.setTemperature(0.2D);
        aiProperties.setFallbackEnabled(true);
        return aiProperties;
    }

    private StructuredDiagnosisResultResponse diagnosis() {
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(0.67D);
        response.setConfidence(0.83D);
        response.setPrerequisiteGaps(List.of("合力方向判断"));
        response.setMisconceptionTags(List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        response.setNeedDiscussion(true);
        response.setSummary("存在把速度方向当作加速度方向的误区");
        return response;
    }

    private StructuredLearningPlanResponse learningPlan() {
        LearningPlanExercisePlanResponse exercisePlan = new LearningPlanExercisePlanResponse();
        exercisePlan.setItemCount(3);
        exercisePlan.setDifficultyLevel("STANDARD");
        exercisePlan.setPracticeGoal("通过纠偏题验证合力与加速度方向关系");

        StructuredLearningPlanResponse response = new StructuredLearningPlanResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setSessionGoal("完成牛顿第二定律误区纠偏");
        response.setPathType("MISCONCEPTION_DISCUSSION");
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定"));
        response.setResourceRequirements(List.of("误区纠偏讲解", "辨析题"));
        response.setExercisePlan(exercisePlan);
        response.setNeedDiscussion(true);
        response.setEstimatedMinutes(30);
        response.setPlanningReason("测试规划");
        return response;
    }

    private StructuredDiscussionResultResponse discussion() {
        StructuredDiscussionResultResponse response = new StructuredDiscussionResultResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定"));
        response.setSynthesisConclusion("综合讨论指出：合力方向决定加速度方向，速度方向不能替代加速度方向。");
        response.setNextAction("进入练习生成");
        return response;
    }

    private StructuredResourceBundleResponse resourceBundle() {
        StructuredResourceBundleResponse response = new StructuredResourceBundleResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setTitle("牛顿第二定律针对性资源包");
        response.setExplanation("先完成受力分析，再确定合力，最后用 F=ma 判断加速度。");
        response.setConceptMap("受力分析 -> 合力 -> F=ma -> 加速度");
        response.setMisconceptionCorrection("纠正 FORCE_ACCELERATION_DIRECTION_CONFUSION：速度方向不能替代加速度方向。");
        response.setDiscussionSummary("综合讨论指出合力方向决定加速度方向。");
        response.setResourceType("EXPLANATION_NOTE");
        response.setDifficultyLevel("STANDARD");
        response.setReviewStatus("APPROVED");
        response.setRetryCount(0);
        return response;
    }

    private List<StructuredExerciseItemResponse> exerciseItems() {
        StructuredExerciseItemResponse item = new StructuredExerciseItemResponse();
        item.setExerciseItemId(1L);
        item.setSessionId(100L);
        item.setTargetKnowledgePointId(1L);
        item.setResourceBundleId(10L);
        item.setQuestionType("CHOICE");
        item.setDifficultyLevel("STANDARD");
        item.setQuestionStem("判断：物体速度向右时，加速度方向也一定向右。");
        item.setOptions(List.of(option("A", "正确"), option("B", "错误")));
        item.setCorrectAnswer("B");
        item.setExplanation("加速度方向由合力方向决定。");
        item.setMisconceptionTarget("FORCE_ACCELERATION_DIRECTION_CONFUSION");
        return List.of(item);
    }

    private ExerciseOptionResponse option(String optionCode,
                                          String optionText) {
        ExerciseOptionResponse option = new ExerciseOptionResponse();
        option.setOptionCode(optionCode);
        option.setOptionText(optionText);
        return option;
    }

    private List<StructuredExerciseRecordResponse> exerciseRecords() {
        return List.of(
                record(false, "FORCE_ACCELERATION_DIRECTION_CONFUSION"),
                record(true, null),
                record(true, null)
        );
    }

    private StructuredExerciseRecordResponse record(boolean correct,
                                                    String misconceptionHit) {
        StructuredExerciseRecordResponse response = new StructuredExerciseRecordResponse();
        response.setSessionId(100L);
        response.setExerciseItemId(1L);
        response.setSubmittedAnswer(correct ? "B" : "A");
        response.setCorrectAnswer("B");
        response.setCorrect(correct);
        response.setScore(correct ? 1D : 0D);
        response.setErrorType(correct ? "NONE" : "OBJECTIVE_CHOICE_ERROR");
        response.setMisconceptionHit(misconceptionHit);
        response.setFeedback(correct ? "作答正确" : "作答错误");
        return response;
    }

    /**
     * 计数型 AI 客户端。
     *
     * @author Codex
     * @since 0.0.1
     */
    private static class CountingAiChatClient implements AiChatClient {

        /**
         * 调用次数。
         */
        private int callCount;

        /**
         * 是否失败。
         */
        private boolean failure;

        /**
         * 返回内容。
         */
        private String content = "";

        /**
         * 最近请求。
         */
        private AiChatRequest lastRequest;

        /**
         * 执行对话补全。
         *
         * @param request 对话请求
         * @return 模型输出文本
         */
        @Override
        public String chat(AiChatRequest request) {
            callCount++;
            lastRequest = request;
            if (failure) {
                throw new IllegalStateException("模拟 AI 反思失败");
            }
            return content;
        }

        public int getCallCount() {
            return callCount;
        }

        public AiChatRequest getLastRequest() {
            return lastRequest;
        }

        public void setFailure(boolean failure) {
            this.failure = failure;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
