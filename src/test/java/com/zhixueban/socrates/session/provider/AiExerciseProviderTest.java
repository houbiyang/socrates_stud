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
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.provider.impl.AiExerciseProvider;
import com.zhixueban.socrates.session.practice.provider.impl.RuleBasedExerciseProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 练习生成 Provider 回退规则测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class AiExerciseProviderTest {

    /**
     * AI_ENABLED=false 时必须稳定使用规则化练习生成。
     */
    @Test
    void disabledAiShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiExerciseProvider provider = newProvider(false, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertTrue(responses.get(0).getQuestionStem().contains("速度向右"));
    }

    /**
     * AI_EXERCISE_ENABLED=false 时必须稳定使用规则化练习生成。
     */
    @Test
    void disabledAiExerciseShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiExerciseProvider provider = newProvider(true, false, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertTrue(responses.get(1).getExplanation().contains("合力"));
    }

    /**
     * AI 练习生成启用但没有 API Key 时必须回退规则化练习生成。
     */
    @Test
    void enabledAiExerciseWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = aiProperties(true, true);
        AiExerciseProvider provider = new AiExerciseProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedExerciseProvider(),
                new ObjectMapper()
        );

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(2, responses.size());
        assertTrue(responses.get(0).getExplanation().contains("加速度方向由合力方向决定"));
    }

    /**
     * AI 返回合法练习 JSON 数组时应使用 AI 题目。
     */
    @Test
    void enabledAiExerciseValidJsonShouldUseAiExerciseItems() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                [
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI 题 1：水平面小车受到 8N 向右拉力和 2N 向左摩擦力，合力方向是什么？",
                    "options": [
                      {"optionCode": "A", "optionText": "向右"},
                      {"optionCode": "B", "optionText": "向左"},
                      {"optionCode": "C", "optionText": "为零"}
                    ],
                    "correctAnswer": "A",
                    "explanation": "合力为 6N 向右，因此加速度方向向右。",
                    "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                    "createdAt": null
                  },
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI 题 2：同一合力作用下，质量越大，加速度如何变化？",
                    "options": [
                      {"optionCode": "A", "optionText": "越大"},
                      {"optionCode": "B", "optionText": "越小"},
                      {"optionCode": "C", "optionText": "不变"}
                    ],
                    "correctAnswer": "B",
                    "explanation": "由 a=F/m 可知，合力一定时质量越大加速度越小。",
                    "misconceptionTarget": "MASS_ACCELERATION_RELATION_ERROR",
                    "createdAt": null
                  }
                ]
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertEquals("AI 题 1：水平面小车受到 8N 向右拉力和 2N 向左摩擦力，合力方向是什么？", responses.get(0).getQuestionStem());
        assertEquals("A", responses.get(0).getCorrectAnswer());
        assertNotNull(responses.get(0).getCreatedAt());
        assertTrue(aiChatClient.getLastRequest().getSystemPrompt().contains("不能生成 exercise_record"));
        assertTrue(aiChatClient.getLastRequest().getSystemPrompt().contains("不能判题"));
    }

    /**
     * AI 返回 Markdown 包裹 JSON 数组时应提取 JSON 并使用 AI 题目。
     */
    @Test
    void enabledAiExerciseMarkdownJsonShouldUseAiExerciseItems() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                以下是练习题：
                ```json
                [
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI Markdown 题 1：合力向右时加速度方向是什么？",
                    "options": [
                      {"optionCode": "A", "optionText": "向右"},
                      {"optionCode": "B", "optionText": "向左"}
                    ],
                    "correctAnswer": "A",
                    "explanation": "加速度方向由合力方向决定。",
                    "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                    "createdAt": null
                  },
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI Markdown 题 2：速度方向能否直接决定加速度方向？",
                    "options": [
                      {"optionCode": "A", "optionText": "能"},
                      {"optionCode": "B", "optionText": "不能"}
                    ],
                    "correctAnswer": "B",
                    "explanation": "应根据合力方向判断加速度方向。",
                    "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                    "createdAt": null
                  }
                ]
                ```
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertEquals("AI Markdown 题 1：合力向右时加速度方向是什么？", responses.get(0).getQuestionStem());
        assertEquals("A", responses.get(0).getCorrectAnswer());
    }

    /**
     * AI 返回包装对象、选项 map 和答案文本时应归一化为可判题的练习题。
     */
    @Test
    void enabledAiExerciseWrappedJsonShouldNormalizeAndUseAiExerciseItems() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "exerciseItems": [
                    {
                      "type": "SINGLE_CHOICE",
                      "difficulty": "STANDARD",
                      "stem": "AI 包装题 1：合力向右时加速度方向是什么？",
                      "options": {"A": "向右", "B": "向左"},
                      "answer": "选项A",
                      "analysis": "加速度方向由合力方向决定。",
                      "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "createdAt": ""
                    },
                    {
                      "type": "判断题",
                      "difficulty": "STANDARD",
                      "question": "AI 包装题 2：速度方向一定等于加速度方向。",
                      "options": ["正确", "错误"],
                      "answer": "错误",
                      "analysis": "速度方向不能直接替代加速度方向。",
                      "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "createdAt": ""
                    }
                  ]
                }
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertEquals("CHOICE", responses.get(0).getQuestionType());
        assertEquals("A", responses.get(0).getCorrectAnswer());
        assertEquals("B", responses.get(1).getCorrectAnswer());
        assertEquals(100L, responses.get(0).getSessionId());
        assertEquals(1L, responses.get(0).getTargetKnowledgePointId());
    }

    /**
     * AI 返回缺字段 JSON 时必须回退规则化练习生成。
     */
    @Test
    void enabledAiExerciseMissingFieldJsonShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                [
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD"
                  }
                ]
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(responses.get(0).getExplanation().contains("加速度方向由合力方向决定"));
    }

    /**
     * AI 返回 correctAnswer 不在 options 中时必须回退规则化练习生成。
     */
    @Test
    void enabledAiExerciseAnswerNotInOptionsShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                [
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI 错误题：合力方向是什么？",
                    "options": [
                      {"optionCode": "A", "optionText": "向右"},
                      {"optionCode": "B", "optionText": "向左"}
                    ],
                    "correctAnswer": "C",
                    "explanation": "合力方向决定加速度方向。",
                    "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                    "createdAt": null
                  },
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI 错误题 2",
                    "options": [
                      {"optionCode": "A", "optionText": "正确"},
                      {"optionCode": "B", "optionText": "错误"}
                    ],
                    "correctAnswer": "A",
                    "explanation": "占位解释。",
                    "misconceptionTarget": "MASS_ACCELERATION_RELATION_ERROR",
                    "createdAt": null
                  }
                ]
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(responses.get(0).getQuestionStem().contains("速度向右"));
    }

    /**
     * AI 返回题目数量不匹配 learning_plan.exercisePlan 时必须回退规则化练习生成。
     */
    @Test
    void enabledAiExerciseWrongItemCountShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                [
                  {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "resourceBundleId": null,
                    "questionType": "CHOICE",
                    "difficultyLevel": "STANDARD",
                    "questionStem": "AI 只返回 1 道题",
                    "options": [
                      {"optionCode": "A", "optionText": "向右"},
                      {"optionCode": "B", "optionText": "向左"}
                    ],
                    "correctAnswer": "A",
                    "explanation": "合力方向决定加速度方向。",
                    "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                    "createdAt": null
                  }
                ]
                """);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(2, responses.size());
        assertTrue(responses.get(0).getQuestionStem().contains("速度向右"));
    }

    /**
     * AI 调用失败时必须回退规则化练习生成。
     */
    @Test
    void enabledAiExerciseFailureShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiExerciseProvider provider = newProvider(true, true, aiChatClient);

        List<StructuredExerciseItemResponse> responses = provider.generate(diagnosis(), learningPlan(2), discussion(), resourceBundle());

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(responses.get(1).getQuestionStem().contains("小车受到向右"));
    }

    private AiExerciseProvider newProvider(boolean enabled,
                                           boolean exerciseEnabled,
                                           CountingAiChatClient aiChatClient) {
        return new AiExerciseProvider(
                aiProperties(enabled, exerciseEnabled),
                aiChatClient,
                new RuleBasedExerciseProvider(),
                new ObjectMapper()
        );
    }

    private AiProperties aiProperties(boolean enabled,
                                      boolean exerciseEnabled) {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(enabled);
        aiProperties.setExerciseEnabled(exerciseEnabled);
        aiProperties.setProvider("deepseek");
        aiProperties.setTemperature(0.2D);
        aiProperties.setFallbackEnabled(true);
        return aiProperties;
    }

    private StructuredDiagnosisResultResponse diagnosis() {
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(0.62D);
        response.setConfidence(0.86D);
        response.setPrerequisiteGaps(List.of("受力分析", "加速度方向判断"));
        response.setMisconceptionTags(List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        response.setNeedDiscussion(true);
        response.setSummary("存在把速度方向当作加速度方向的误区");
        return response;
    }

    private StructuredLearningPlanResponse learningPlan(Integer itemCount) {
        StructuredLearningPlanResponse response = new StructuredLearningPlanResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setSessionGoal("通过练习验证牛顿第二定律纠偏效果");
        response.setPathType("MISCONCEPTION_DISCUSSION");
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定"));
        response.setResourceRequirements(List.of("误区纠偏讲解", "辨析题"));
        LearningPlanExercisePlanResponse exercisePlan = new LearningPlanExercisePlanResponse();
        exercisePlan.setItemCount(itemCount);
        exercisePlan.setDifficultyLevel("STANDARD");
        exercisePlan.setPracticeGoal("验证合力、质量和加速度关系");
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
        response.setSynthesisConclusion("综合讨论指出：合力方向决定加速度方向，速度方向不能直接替代加速度方向。");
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
                throw new IllegalStateException("模拟 AI 练习失败");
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
