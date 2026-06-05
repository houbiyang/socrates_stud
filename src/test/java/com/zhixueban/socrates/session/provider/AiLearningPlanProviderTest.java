package com.zhixueban.socrates.session.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.impl.OpenAiCompatibleAiChatClient;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.impl.AiLearningPlanProvider;
import com.zhixueban.socrates.session.learningplan.provider.impl.RuleBasedLearningPlanProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * AI 学习规划 Provider 回退规则测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class AiLearningPlanProviderTest {

    /**
     * AI_ENABLED=false 时必须稳定使用规则化 Provider。
     */
    @Test
    void disabledAiShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiLearningPlanProvider provider = newProvider(false, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals("MISCONCEPTION_DISCUSSION", response.getPathType());
        assertEquals("围绕牛顿第二定律误区完成一次结构化深度讨论", response.getSessionGoal());
    }

    /**
     * AI_ENABLED=true 但 AI 调用失败时必须自动回退规则化 Provider。
     */
    @Test
    void enabledAiFailureShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiLearningPlanProvider provider = newProvider(true, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("MISCONCEPTION_DISCUSSION", response.getPathType());
        assertEquals("围绕牛顿第二定律误区完成一次结构化深度讨论", response.getSessionGoal());
    }

    /**
     * AI_LEARNING_PLAN_ENABLED=false 时必须稳定使用规则化 Provider。
     */
    @Test
    void disabledAiLearningPlanShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiLearningPlanProvider provider = newProvider(true, false, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals("MISCONCEPTION_DISCUSSION", response.getPathType());
    }

    /**
     * AI_ENABLED=true 但没有 API Key 时必须自动回退规则化 Provider。
     */
    @Test
    void enabledAiWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(true);
        aiProperties.setLearningPlanEnabled(true);
        aiProperties.setProvider("deepseek");
        aiProperties.setFallbackEnabled(true);
        AiLearningPlanProvider provider = new AiLearningPlanProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedLearningPlanProvider(),
                new ObjectMapper()
        );

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals("MISCONCEPTION_DISCUSSION", response.getPathType());
        assertEquals("围绕牛顿第二定律误区完成一次结构化深度讨论", response.getSessionGoal());
    }

    /**
     * AI 返回合法 JSON 时应使用 AI 规划结果。
     */
    @Test
    void enabledAiValidJsonShouldUseAiPlan() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "sessionGoal": "AI 生成的牛顿第二定律纠偏规划",
                  "pathType": "MISCONCEPTION_DISCUSSION",
                  "prerequisiteRepairItems": ["速度与加速度区分"],
                  "discussionFocus": ["AI 讨论焦点：合力方向如何决定加速度方向"],
                  "resourceRequirements": ["AI 资源需求：合力与加速度方向图示"],
                  "exercisePlan": {
                    "itemCount": 5,
                    "difficultyLevel": "MEDIUM",
                    "practiceGoal": "AI 练习目标：纠正方向误区"
                  },
                  "needDiscussion": true,
                  "estimatedMinutes": 28,
                  "planningReason": "AI 基于掌握度和误区标签生成"
                }
                """);
        AiLearningPlanProvider provider = newProvider(true, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI 生成的牛顿第二定律纠偏规划", response.getSessionGoal());
        assertEquals("AI 讨论焦点：合力方向如何决定加速度方向", response.getDiscussionFocus().get(0));
    }

    /**
     * AI 返回前后说明包裹 JSON 时应提取 JSON 并使用 AI 规划结果。
     */
    @Test
    void enabledAiWrappedJsonShouldUseAiPlan() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                下面是结构化学习规划：
                ```json
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "sessionGoal": "AI 包裹 JSON 规划",
                  "pathType": "MISCONCEPTION_DISCUSSION",
                  "prerequisiteRepairItems": ["受力分析"],
                  "discussionFocus": ["AI 包裹 JSON 讨论焦点"],
                  "resourceRequirements": ["AI 包裹 JSON 资源需求"],
                  "exercisePlan": {
                    "itemCount": 2,
                    "difficultyLevel": "MEDIUM",
                    "practiceGoal": "验证合力与加速度关系"
                  },
                  "needDiscussion": true,
                  "estimatedMinutes": 25,
                  "planningReason": "模型返回了 Markdown 包裹 JSON"
                }
                ```
                请直接使用。
                """);
        AiLearningPlanProvider provider = newProvider(true, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI 包裹 JSON 规划", response.getSessionGoal());
        assertEquals("AI 包裹 JSON 讨论焦点", response.getDiscussionFocus().get(0));
    }

    /**
     * AI 返回 learningPlan 包装和字符串字段时应归一化为当前 DTO。
     */
    @Test
    void enabledAiWrappedPlanWithTextFieldsShouldNormalizeAndUseAiPlan() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "learningPlan": {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "sessionGoal": "AI 归一化学习规划",
                    "pathType": "MISCONCEPTION_DISCUSSION",
                    "prerequisiteRepairItems": "先复习受力分析",
                    "discussionFocus": "合力方向为什么决定加速度方向",
                    "resourceRequirements": "需要合力与加速度方向对比图",
                    "exercisePlan": "生成 2 道单选纠偏题",
                    "needDiscussion": true,
                    "estimatedMinutes": 24,
                    "planningReason": "模型返回了包装对象和字符串字段"
                  }
                }
                """);
        AiLearningPlanProvider provider = newProvider(true, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI 归一化学习规划", response.getSessionGoal());
        assertEquals("合力方向为什么决定加速度方向", response.getDiscussionFocus().get(0));
        assertEquals("需要合力与加速度方向对比图", response.getResourceRequirements().get(0));
        assertEquals(2, response.getExercisePlan().getItemCount());
        assertEquals("生成 2 道单选纠偏题", response.getExercisePlan().getPracticeGoal());
    }

    /**
     * AI 返回非 JSON 时必须回退规则化 Provider。
     */
    @Test
    void enabledAiNonJsonShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("这里不是 JSON");
        AiLearningPlanProvider provider = newProvider(true, aiChatClient);

        StructuredLearningPlanResponse response = provider.generate(diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("MISCONCEPTION_DISCUSSION", response.getPathType());
    }

    private AiLearningPlanProvider newProvider(boolean enabled,
                                               CountingAiChatClient aiChatClient) {
        return newProvider(enabled, true, aiChatClient);
    }

    private AiLearningPlanProvider newProvider(boolean enabled,
                                               boolean learningPlanEnabled,
                                               CountingAiChatClient aiChatClient) {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(enabled);
        aiProperties.setLearningPlanEnabled(learningPlanEnabled);
        aiProperties.setProvider("deepseek");
        aiProperties.setTemperature(0.2D);
        aiProperties.setFallbackEnabled(true);
        return new AiLearningPlanProvider(
                aiProperties,
                aiChatClient,
                new RuleBasedLearningPlanProvider(),
                new ObjectMapper()
        );
    }

    private com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse diagnosis() {
        com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse response =
                new com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse();
        response.setStudySessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(0.67D);
        response.setConfidence(0.83D);
        response.setPrerequisiteGaps(List.of("合力方向判断", "速度与加速度区分"));
        response.setMisconceptionTags(List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        response.setNeedDiscussion(true);
        response.setSummary("存在加速度方向误区");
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
         * 执行对话补全。
         *
         * @param request 对话请求
         * @return 模型输出文本
         */
        @Override
        public String chat(AiChatRequest request) {
            callCount++;
            if (failure) {
                throw new IllegalStateException("模拟 AI 失败");
            }
            return content;
        }

        public int getCallCount() {
            return callCount;
        }

        public void setFailure(boolean failure) {
            this.failure = failure;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
