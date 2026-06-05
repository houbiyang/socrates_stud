package com.zhixueban.socrates.session.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.impl.OpenAiCompatibleAiChatClient;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.impl.AiResourceProvider;
import com.zhixueban.socrates.session.resource.provider.impl.AiResourceReviewProvider;
import com.zhixueban.socrates.session.resource.provider.impl.RuleBasedResourceProvider;
import com.zhixueban.socrates.session.resource.provider.impl.RuleBasedResourceReviewProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 资源生成与审核 Provider 回退规则测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class AiResourceProviderTest {

    /**
     * AI_RESOURCE_ENABLED=false 时必须稳定使用规则化资源生成。
     */
    @Test
    void disabledAiResourceShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiResourceProvider provider = newResourceProvider(false, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(0, aiChatClient.getCallCount());
        assertTrue(response.getTitle().contains("牛顿第二定律针对性资源包"));
        assertEquals("PENDING", response.getReviewStatus());
    }

    /**
     * AI_RESOURCE_REVIEW_ENABLED=false 时必须稳定使用规则化审核。
     */
    @Test
    void disabledAiResourceReviewShouldUseRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiResourceReviewProvider provider = newReviewProvider(true, false, aiChatClient);

        ResourceReviewResultResponse response = provider.review(resourceBundle(), diagnosis(), discussion());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(true, response.getPassed());
        assertEquals(0, response.getRetryCount());
    }

    /**
     * AI 资源生成启用但没有 API Key 时必须回退规则化资源生成。
     */
    @Test
    void enabledAiResourceWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = aiProperties(true, true, false);
        AiResourceProvider provider = new AiResourceProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedResourceProvider(),
                new ObjectMapper()
        );

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertTrue(response.getMisconceptionCorrection().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        assertEquals("PENDING", response.getReviewStatus());
    }

    /**
     * AI 资源审核启用但没有 API Key 时必须回退规则化审核。
     */
    @Test
    void enabledAiResourceReviewWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = aiProperties(true, false, true);
        AiResourceReviewProvider provider = new AiResourceReviewProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedResourceReviewProvider(),
                new ObjectMapper()
        );

        ResourceReviewResultResponse response = provider.review(resourceBundle(), diagnosis(), discussion());

        assertEquals(true, response.getPassed());
        assertEquals(0, response.getRetryCount());
    }

    /**
     * AI 返回合法资源 JSON 时应使用 AI 资源包。
     */
    @Test
    void enabledAiResourceValidJsonShouldUseAiResourceBundle() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "title": "AI 牛顿第二定律纠偏资源",
                  "explanation": "AI 讲解：先分析受力，再用合力判断加速度方向。",
                  "conceptMap": "受力分析 -> 合力 -> 加速度方向",
                  "misconceptionCorrection": "纠正 FORCE_ACCELERATION_DIRECTION_CONFUSION：速度方向不能替代加速度方向。",
                  "discussionSummary": "综合讨论指出合力方向决定加速度方向。",
                  "resourceType": "EXPLANATION_NOTE",
                  "difficultyLevel": "STANDARD",
                  "reviewStatus": "PENDING",
                  "reviewIssues": [],
                  "retryCount": 0,
                  "createdAt": null
                }
                """);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI 牛顿第二定律纠偏资源", response.getTitle());
        assertTrue(response.getMisconceptionCorrection().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    /**
     * AI 返回合法审核 JSON 时应使用 AI 审核结果。
     */
    @Test
    void enabledAiResourceReviewValidJsonShouldUseAiReviewResult() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "passed": false,
                  "issues": ["补充 discussionSummary 中的合力方向结论"],
                  "retryCount": 0,
                  "reviewedAt": null
                }
                """);
        AiResourceReviewProvider provider = newReviewProvider(true, true, aiChatClient);

        ResourceReviewResultResponse response = provider.review(resourceBundle(), diagnosis(), discussion());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(false, response.getPassed());
        assertTrue(response.getIssues().get(0).contains("discussionSummary"));
    }

    /**
     * AI 资源生成失败时必须回退规则化资源生成。
     */
    @Test
    void enabledAiResourceFailureShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(response.getTitle().contains("牛顿第二定律针对性资源包"));
    }

    /**
     * AI 返回 Markdown 包裹 JSON 时应提取 JSON 并使用 AI 资源包。
     */
    @Test
    void enabledAiResourceMarkdownJsonShouldUseAiResourceBundle() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                资源包如下：
                ```json
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "title": "AI Markdown 资源包",
                  "explanation": "先分析受力，再根据合力使用 F=ma 判断加速度。",
                  "conceptMap": "受力分析 -> 合力 -> 加速度",
                  "misconceptionCorrection": "纠正 FORCE_ACCELERATION_DIRECTION_CONFUSION：速度方向不能替代加速度方向。",
                  "discussionSummary": "综合讨论指出合力方向决定加速度方向。",
                  "resourceType": "EXPLANATION_NOTE",
                  "difficultyLevel": "STANDARD",
                  "reviewStatus": "PENDING",
                  "reviewIssues": [],
                  "retryCount": 0,
                  "createdAt": null
                }
                ```
                """);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI Markdown 资源包", response.getTitle());
        assertTrue(response.getExplanation().contains("F=ma"));
    }

    /**
     * AI 返回包装对象、字段别名和对象型 conceptMap 时应归一化为资源包。
     */
    @Test
    void enabledAiResourceWrappedJsonShouldNormalizeAndUseAiResourceBundle() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "resourceBundle": {
                    "resourceTitle": "AI 包装资源包",
                    "content": "先分析受力，再根据合力方向使用 F=ma 判断加速度。",
                    "concept_map": {"nodes":["受力分析","合力","加速度"],"edges":["决定"]},
                    "correction": "纠正 FORCE_ACCELERATION_DIRECTION_CONFUSION：速度方向不能替代加速度方向。",
                    "discussionConclusion": "综合讨论指出合力方向决定加速度方向。",
                    "resource_type": "EXPLANATION_NOTE",
                    "difficulty": "STANDARD",
                    "review_status": "PENDING",
                    "reviewIssues": "可继续补充图示",
                    "createdAt": ""
                  }
                }
                """);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("AI 包装资源包", response.getTitle());
        assertTrue(response.getConceptMap().contains("受力分析"));
        assertEquals(0, response.getRetryCount());
        assertEquals(1, response.getReviewIssues().size());
    }

    /**
     * AI 返回长文本 resourceType 时应归一化为数据库可存的资源类型枚举。
     */
    @Test
    void enabledAiResourceLongResourceTypeShouldNormalizeToEnum() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "title": "AI 长类型资源包",
                  "explanation": "先分析受力，再根据合力使用 F=ma 判断加速度。",
                  "conceptMap": "受力分析 -> 合力 -> 加速度",
                  "misconceptionCorrection": "纠正 FORCE_ACCELERATION_DIRECTION_CONFUSION：速度方向不能替代加速度方向。",
                  "discussionSummary": "综合讨论指出合力方向决定加速度方向。",
                  "resourceType": "这是一份围绕牛顿第二定律误区纠偏的讲解型学习资源，适合进入资源包保存",
                  "difficultyLevel": "STANDARD",
                  "reviewStatus": "PENDING",
                  "reviewIssues": [],
                  "retryCount": 0,
                  "createdAt": null
                }
                """);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("EXPLANATION_NOTE", response.getResourceType());
    }

    /**
     * AI 返回缺字段 JSON 时必须回退规则化资源生成。
     */
    @Test
    void enabledAiResourceMissingFieldJsonShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "title": "缺字段资源",
                  "retryCount": 0
                }
                """);
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(response.getExplanation().contains("F=ma"));
    }

    /**
     * AI 返回空内容时必须回退规则化资源生成。
     */
    @Test
    void enabledAiResourceEmptyContentShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("");
        AiResourceProvider provider = newResourceProvider(true, true, aiChatClient);

        StructuredResourceBundleResponse response = provider.generate(diagnosis(), learningPlan(), discussion(), 0);

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("PENDING", response.getReviewStatus());
    }

    /**
     * AI 审核返回缺字段 JSON 时必须回退规则化审核。
     */
    @Test
    void enabledAiResourceReviewMissingFieldJsonShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "passed": false,
                  "retryCount": 0
                }
                """);
        AiResourceReviewProvider provider = newReviewProvider(true, true, aiChatClient);

        ResourceReviewResultResponse response = provider.review(resourceBundle(), diagnosis(), discussion());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(true, response.getPassed());
    }

    private AiResourceProvider newResourceProvider(boolean enabled,
                                                   boolean resourceEnabled,
                                                   CountingAiChatClient aiChatClient) {
        return new AiResourceProvider(
                aiProperties(enabled, resourceEnabled, false),
                aiChatClient,
                new RuleBasedResourceProvider(),
                new ObjectMapper()
        );
    }

    private AiResourceReviewProvider newReviewProvider(boolean enabled,
                                                       boolean resourceReviewEnabled,
                                                       CountingAiChatClient aiChatClient) {
        return new AiResourceReviewProvider(
                aiProperties(enabled, false, resourceReviewEnabled),
                aiChatClient,
                new RuleBasedResourceReviewProvider(),
                new ObjectMapper()
        );
    }

    private AiProperties aiProperties(boolean enabled,
                                      boolean resourceEnabled,
                                      boolean resourceReviewEnabled) {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(enabled);
        aiProperties.setResourceEnabled(resourceEnabled);
        aiProperties.setResourceReviewEnabled(resourceReviewEnabled);
        aiProperties.setProvider("deepseek");
        aiProperties.setTemperature(0.2D);
        aiProperties.setFallbackEnabled(true);
        return aiProperties;
    }

    private com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse diagnosis() {
        com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse response =
                new com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse();
        response.setStudySessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(0.67D);
        response.setConfidence(0.83D);
        response.setPrerequisiteGaps(List.of("速度与加速度区分"));
        response.setMisconceptionTags(List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
        response.setNeedDiscussion(true);
        response.setSummary("存在加速度方向误区");
        return response;
    }

    private com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse learningPlan() {
        com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse response =
                new com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setSessionGoal("围绕牛顿第二定律误区完成一次结构化深度讨论");
        response.setPathType("MISCONCEPTION_DISCUSSION");
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定而不是由速度方向决定"));
        response.setResourceRequirements(List.of("牛顿第二定律误区对比材料"));
        response.setNeedDiscussion(true);
        response.setEstimatedMinutes(30);
        response.setPlanningReason("测试规划");
        return response;
    }

    private com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse discussion() {
        com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse response =
                new com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定而不是由速度方向决定"));
        response.setSynthesisConclusion("综合讨论指出：合力方向决定加速度方向，速度方向不能直接替代加速度方向。");
        response.setNextAction("进入资源生成");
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
        response.setReviewStatus("PENDING");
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
         * 执行对话补全。
         *
         * @param request 对话请求
         * @return 模型输出文本
         */
        @Override
        public String chat(AiChatRequest request) {
            callCount++;
            if (failure) {
                throw new IllegalStateException("模拟 AI 资源失败");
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
