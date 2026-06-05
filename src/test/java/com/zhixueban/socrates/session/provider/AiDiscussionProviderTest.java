package com.zhixueban.socrates.session.provider;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.impl.OpenAiCompatibleAiChatClient;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.impl.AiDiscussionProvider;
import com.zhixueban.socrates.session.discussion.provider.impl.RuleBasedDiscussionProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * AI 深度讨论 Provider 回退规则测试。
 *
 * @author Codex
 * @since 0.0.1
 */
class AiDiscussionProviderTest {

    /**
     * AI_ENABLED=false 时必须稳定使用规则化 Provider。
     */
    @Test
    void disabledAiShouldUseRuleBasedDiscussionProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiDiscussionProvider provider = newProvider(false, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(6, response.getMessages().size());
        assertTrue(response.getMessages().stream().anyMatch(message -> "SYNTHESIS".equals(message.getSpeakerAgent())));
    }

    /**
     * AI_DISCUSSION_ENABLED=false 时必须稳定使用规则化 Provider。
     */
    @Test
    void disabledAiDiscussionShouldUseRuleBasedDiscussionProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiDiscussionProvider provider = newProvider(true, false, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(0, aiChatClient.getCallCount());
        assertEquals(6, response.getMessages().size());
    }

    /**
     * AI 讨论启用但没有 API Key 时必须回退规则化 Provider。
     */
    @Test
    void enabledAiDiscussionWithoutApiKeyShouldFallbackToRuleBasedProvider() {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(true);
        aiProperties.setDiscussionEnabled(true);
        aiProperties.setProvider("deepseek");
        aiProperties.setFallbackEnabled(true);
        AiDiscussionProvider provider = new AiDiscussionProvider(
                aiProperties,
                new OpenAiCompatibleAiChatClient(aiProperties, new ObjectMapper()),
                new RuleBasedDiscussionProvider(),
                new ObjectMapper()
        );

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(6, response.getMessages().size());
        assertTrue(response.getSynthesisConclusion().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    /**
     * AI 调用失败时必须自动回退规则化 Provider。
     */
    @Test
    void enabledAiDiscussionFailureShouldFallbackToRuleBasedProvider() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setFailure(true);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(6, response.getMessages().size());
        assertTrue(response.getSynthesisConclusion().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));
    }

    /**
     * AI 返回合法 JSON 时应使用 AI 讨论结果。
     */
    @Test
    void enabledAiDiscussionValidJsonShouldUseAiDiscussion() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["AI 讨论焦点：合力方向决定加速度方向"],
                  "messages": [
                    {
                      "sessionId": 100,
                      "targetKnowledgePointId": 1,
                      "discussionFocus": "AI 讨论焦点：合力方向决定加速度方向",
                      "roundNo": 1,
                      "speakerAgent": "MODERATOR",
                      "messageType": "DISCUSSION_BRIEF",
                      "argumentTitle": "AI 引导师开场",
                      "argumentContent": "围绕合力方向与加速度方向建立讨论任务。",
                      "evidence": "来自 learning_plan.discussionFocus",
                      "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "studentIntervention": "预留学生介入",
                      "synthesisConclusion": "",
                      "nextAction": "交由正方解释"
                    },
                    {
                      "sessionId": 100,
                      "targetKnowledgePointId": 1,
                      "discussionFocus": "AI 讨论焦点：合力方向决定加速度方向",
                      "roundNo": 1,
                      "speakerAgent": "PRO",
                      "messageType": "THESIS_ARGUMENT",
                      "argumentTitle": "AI 正方解释",
                      "argumentContent": "先受力分析，再由合力方向确定加速度方向。",
                      "evidence": "F=ma",
                      "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "studentIntervention": "预留学生介入",
                      "synthesisConclusion": "",
                      "nextAction": "交由反方质疑"
                    },
                    {
                      "sessionId": 100,
                      "targetKnowledgePointId": 1,
                      "discussionFocus": "AI 讨论焦点：合力方向决定加速度方向",
                      "roundNo": 1,
                      "speakerAgent": "CON",
                      "messageType": "COUNTER_ARGUMENT",
                      "argumentTitle": "AI 反方质疑",
                      "argumentContent": "如果把速度方向当加速度方向，就会忽略合力作用。",
                      "evidence": "误区标签来自 diagnosis_report.misconceptionTags",
                      "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "studentIntervention": "预留学生介入",
                      "synthesisConclusion": "",
                      "nextAction": "进入第二轮修正"
                    },
                    {
                      "sessionId": 100,
                      "targetKnowledgePointId": 1,
                      "discussionFocus": "AI 讨论焦点：合力方向决定加速度方向",
                      "roundNo": 2,
                      "speakerAgent": "SYNTHESIS",
                      "messageType": "SYNTHESIS_ARGUMENT",
                      "argumentTitle": "AI 综合结论",
                      "argumentContent": "合力方向决定加速度方向，速度方向不能直接替代加速度方向。",
                      "evidence": "综合正方解释和反方质疑",
                      "misconceptionTarget": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                      "studentIntervention": "预留学生介入",
                      "synthesisConclusion": "AI 综合结论：先画受力图，再求合力，用 F=ma 判断加速度方向。",
                      "nextAction": "进入资源生成"
                    }
                  ],
                  "synthesisConclusion": "AI 综合结论：先画受力图，再求合力，用 F=ma 判断加速度方向。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(4, response.getMessages().size());
        assertEquals("AI 综合结论：先画受力图，再求合力，用 F=ma 判断加速度方向。", response.getSynthesisConclusion());
    }

    /**
     * AI 返回包装对象、turns 别名和中文角色时应归一化为当前讨论 DTO。
     */
    @Test
    void enabledAiDiscussionWrappedJsonShouldNormalizeAndUseAiDiscussion() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "discussionResult": {
                    "sessionId": 100,
                    "targetKnowledgePointId": 1,
                    "skipped": false,
                    "skipReason": "",
                    "discussionFocus": "合力方向为什么决定加速度方向",
                    "turns": [
                      {
                        "sessionId": 100,
                        "targetKnowledgePointId": 1,
                        "discussionFocus": "合力方向为什么决定加速度方向",
                        "roundNo": 1,
                        "speaker": "引导师",
                        "messageType": "DISCUSSION_BRIEF",
                        "title": "明确讨论任务",
                        "content": "先判断合力方向，再判断加速度方向。",
                        "evidence": "learning_plan.discussionFocus",
                        "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                        "studentPrompt": "请学生说出合力方向",
                        "synthesisConclusion": "",
                        "next": "交给正方解释"
                      },
                      {
                        "sessionId": 100,
                        "targetKnowledgePointId": 1,
                        "discussionFocus": "合力方向为什么决定加速度方向",
                        "roundNo": 1,
                        "speaker": "正方",
                        "messageType": "THESIS_ARGUMENT",
                        "title": "正向解释",
                        "content": "牛顿第二定律说明合力决定加速度。",
                        "evidence": "F=ma",
                        "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                        "studentPrompt": "请学生复述 F=ma",
                        "synthesisConclusion": "",
                        "next": "交给反方质疑"
                      },
                      {
                        "sessionId": 100,
                        "targetKnowledgePointId": 1,
                        "discussionFocus": "合力方向为什么决定加速度方向",
                        "roundNo": 1,
                        "speaker": "反方",
                        "messageType": "COUNTER_ARGUMENT",
                        "title": "质疑速度方向",
                        "content": "速度方向不能直接替代加速度方向。",
                        "evidence": "诊断误区标签",
                        "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                        "studentPrompt": "请学生区分速度和加速度",
                        "synthesisConclusion": "",
                        "next": "进入综合"
                      },
                      {
                        "sessionId": 100,
                        "targetKnowledgePointId": 1,
                        "discussionFocus": "合力方向为什么决定加速度方向",
                        "roundNo": 2,
                        "speaker": "综合",
                        "messageType": "SYNTHESIS_ARGUMENT",
                        "title": "综合结论",
                        "content": "先受力分析，再求合力，用 F=ma 判断加速度。",
                        "evidence": "综合讨论",
                        "misconceptionTag": "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                        "studentPrompt": "请学生完成纠偏练习",
                        "synthesisConclusion": "AI 归一化讨论结论：合力方向决定加速度方向。",
                        "next": "进入资源生成"
                      }
                    ],
                    "synthesisConclusion": "AI 归一化讨论结论：合力方向决定加速度方向。",
                    "nextAction": "进入资源生成"
                  }
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(4, response.getMessages().size());
        assertEquals("合力方向为什么决定加速度方向", response.getDiscussionFocus().get(0));
        assertEquals("MODERATOR", response.getMessages().get(0).getSpeakerAgent());
        assertEquals("PRO", response.getMessages().get(1).getSpeakerAgent());
        assertEquals("CON", response.getMessages().get(2).getSpeakerAgent());
        assertEquals("SYNTHESIS", response.getMessages().get(3).getSpeakerAgent());
        assertEquals("AI 归一化讨论结论：合力方向决定加速度方向。", response.getSynthesisConclusion());
    }

    /**
     * AI 返回消息过多时应裁剪为最多 6 条，并保留四类角色。
     */
    @Test
    void enabledAiDiscussionTooManyMessagesShouldTrimAndUseAiDiscussion() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"MODERATOR","messageType":"DISCUSSION_BRIEF","argumentTitle":"引导 1","argumentContent":"明确讨论问题。","evidence":"规划焦点","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生先判断合力","synthesisConclusion":"","nextAction":"正方解释"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"PRO","messageType":"THESIS_ARGUMENT","argumentTitle":"正方 1","argumentContent":"合力决定加速度。","evidence":"F=ma","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"复述公式","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"CON","messageType":"COUNTER_ARGUMENT","argumentTitle":"反方 1","argumentContent":"速度方向不能替代加速度。","evidence":"误区标签","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"区分速度加速度","synthesisConclusion":"","nextAction":"正方补充"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"PRO","messageType":"THESIS_ARGUMENT","argumentTitle":"正方 2","argumentContent":"先画受力图再求合力。","evidence":"受力分析步骤","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"画受力图","synthesisConclusion":"","nextAction":"反方补充"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"CON","messageType":"COUNTER_ARGUMENT","argumentTitle":"反方 2","argumentContent":"合力为零时加速度为零。","evidence":"平衡状态","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"判断合力是否为零","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":3,"speakerAgent":"PRO","messageType":"THESIS_ARGUMENT","argumentTitle":"正方 3","argumentContent":"冗余补充内容。","evidence":"冗余证据","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"冗余介入","synthesisConclusion":"","nextAction":"继续"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":3,"speakerAgent":"CON","messageType":"COUNTER_ARGUMENT","argumentTitle":"反方 3","argumentContent":"冗余质疑内容。","evidence":"冗余证据","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"冗余介入","synthesisConclusion":"","nextAction":"继续"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":3,"speakerAgent":"SYNTHESIS","messageType":"SYNTHESIS_ARGUMENT","argumentTitle":"最终综合","argumentContent":"合力方向决定加速度方向。","evidence":"综合所有讨论","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"完成纠偏练习","synthesisConclusion":"AI 裁剪讨论结论：先求合力，再判断加速度方向。","nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 裁剪讨论结论：先求合力，再判断加速度方向。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(6, response.getMessages().size());
        assertTrue(response.getMessages().stream().allMatch(message -> message.getRoundNo() <= 2));
        assertTrue(response.getMessages().stream().anyMatch(message -> "MODERATOR".equals(message.getSpeakerAgent())));
        assertTrue(response.getMessages().stream().anyMatch(message -> "PRO".equals(message.getSpeakerAgent())));
        assertTrue(response.getMessages().stream().anyMatch(message -> "CON".equals(message.getSpeakerAgent())));
        assertTrue(response.getMessages().stream().anyMatch(message -> "SYNTHESIS".equals(message.getSpeakerAgent())));
        assertEquals("AI 裁剪讨论结论：先求合力，再判断加速度方向。", response.getSynthesisConclusion());
    }

    /**
     * AI 消息缺少 studentIntervention 时应补默认学生介入提示。
     */
    @Test
    void enabledAiDiscussionMissingStudentInterventionShouldFillDefault() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"MODERATOR","argumentTitle":"引导","argumentContent":"明确讨论问题。","evidence":"规划焦点","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","synthesisConclusion":"","nextAction":"正方解释"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"PRO","argumentTitle":"正方","argumentContent":"合力决定加速度。","evidence":"F=ma","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"CON","argumentTitle":"反方","argumentContent":"速度方向不能替代加速度方向。","evidence":"误区标签","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"SYNTHESIS","argumentTitle":"综合","argumentContent":"先求合力，再判断加速度方向。","evidence":"综合讨论","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","synthesisConclusion":"AI 默认学生介入测试结论。","nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 默认学生介入测试结论。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(4, response.getMessages().size());
        assertTrue(response.getMessages().stream().allMatch(message -> message.getStudentIntervention().contains("合力方向")));
        assertTrue(response.getMessages().stream().allMatch(message -> message.getMessageType() != null && !message.getMessageType().isBlank()));
        assertEquals("AI 默认学生介入测试结论。", response.getSynthesisConclusion());
    }

    /**
     * AI 消息缺少 evidence 时应补默认依据。
     */
    @Test
    void enabledAiDiscussionMissingEvidenceShouldFillDefault() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"MODERATOR","argumentTitle":"引导","argumentContent":"明确讨论问题。","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生判断合力方向","synthesisConclusion":"","nextAction":"正方解释"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"PRO","argumentTitle":"正方","argumentContent":"合力决定加速度。","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生复述公式","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"CON","argumentTitle":"反方","argumentContent":"速度方向不能替代加速度方向。","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生区分速度加速度","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"SYNTHESIS","argumentTitle":"综合","argumentContent":"先求合力，再判断加速度方向。","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生完成练习","synthesisConclusion":"AI 默认依据测试结论。","nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 默认依据测试结论。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(response.getMessages().stream().allMatch(message -> message.getEvidence().contains("F=ma")));
        assertEquals("AI 默认依据测试结论。", response.getSynthesisConclusion());
    }

    /**
     * AI 消息缺少 misconceptionTarget 时应使用诊断误区标签补齐。
     */
    @Test
    void enabledAiDiscussionMissingMisconceptionTargetShouldFillFromDiagnosis() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"MODERATOR","argumentTitle":"引导","argumentContent":"明确讨论问题。","evidence":"规划焦点","studentIntervention":"学生判断合力方向","synthesisConclusion":"","nextAction":"正方解释"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"PRO","argumentTitle":"正方","argumentContent":"合力决定加速度。","evidence":"F=ma","studentIntervention":"学生复述公式","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"CON","argumentTitle":"反方","argumentContent":"速度方向不能替代加速度方向。","evidence":"误区标签","studentIntervention":"学生区分速度加速度","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"SYNTHESIS","argumentTitle":"综合","argumentContent":"先求合力，再判断加速度方向。","evidence":"综合讨论","studentIntervention":"学生完成练习","synthesisConclusion":"AI 默认误区标签测试结论。","nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 默认误区标签测试结论。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertTrue(response.getMessages().stream()
                .allMatch(message -> "FORCE_ACCELERATION_DIRECTION_CONFUSION".equals(message.getMisconceptionTarget())));
        assertEquals("AI 默认误区标签测试结论。", response.getSynthesisConclusion());
    }

    /**
     * AI 返回 OPENING 等非项目枚举 messageType 时应归一化为已有枚举值。
     */
    @Test
    void enabledAiDiscussionUnsupportedMessageTypeShouldNormalizeToKnownEnum() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "skipReason": "",
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"MODERATOR","messageType":"OPENING","argumentTitle":"引导","argumentContent":"明确讨论问题。","evidence":"规划焦点","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生判断合力方向","synthesisConclusion":"","nextAction":"正方解释"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"PRO","messageType":"PRO_ARGUMENT","argumentTitle":"正方","argumentContent":"合力决定加速度。","evidence":"F=ma","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生复述公式","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":1,"speakerAgent":"CON","messageType":"CHALLENGE","argumentTitle":"反方","argumentContent":"速度方向不能替代加速度方向。","evidence":"误区标签","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生区分速度加速度","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":"合力方向为什么决定加速度方向","roundNo":2,"speakerAgent":"SYNTHESIS","messageType":"SUMMARY","argumentTitle":"综合","argumentContent":"先求合力，再判断加速度方向。","evidence":"综合讨论","misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生完成练习","synthesisConclusion":"AI 消息类型归一化测试结论。","nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 消息类型归一化测试结论。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals("DISCUSSION_BRIEF", response.getMessages().get(0).getMessageType());
        assertEquals("THESIS_ARGUMENT", response.getMessages().get(1).getMessageType());
        assertEquals("COUNTER_ARGUMENT", response.getMessages().get(2).getMessageType());
        assertEquals("SYNTHESIS_ARGUMENT", response.getMessages().get(3).getMessageType());
        assertEquals("AI 消息类型归一化测试结论。", response.getSynthesisConclusion());
    }

    /**
     * AI 返回 result 包装、discussionMessages 别名和缺少消息上下文时应补齐。
     */
    @Test
    void enabledAiDiscussionSimplifiedModelOutputShouldFillContextDefaults() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "result": {
                    "discussionFocus": "合力方向为什么决定加速度方向",
                    "discussionMessages": [
                      {"role":"GUIDE","type":"OPENING","title":"引导问题","message":"先判断物体受到哪些力。","basis":"学习规划要求讨论合力与加速度方向","studentQuestion":"请学生画出受力图","next":"进入正方解释"},
                      {"role":"SUPPORTER","type":"PRO_ARGUMENT","title":"正向解释","message":"牛顿第二定律说明合力决定加速度。","reason":"F=ma","studentQuestion":"请学生指出合力方向","next":"进入反方质疑"},
                      {"role":"CRITIC","type":"QUESTIONING","title":"质疑误区","message":"不能把速度方向直接当成加速度方向。","support":"诊断误区标签","misconception":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentQuestion":"请学生区分速度和加速度","next":"进入综合"},
                      {"role":"SUMMARIZER","type":"CONCLUSION","title":"综合结论","message":"先做受力分析，再由合力方向判断加速度方向。","basis":"综合正反方讨论","studentQuestion":"请学生完成纠偏练习","summary":"AI 简化输出综合结论。","next":"进入资源生成"}
                    ]
                  }
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(100L, response.getSessionId());
        assertEquals(1L, response.getTargetKnowledgePointId());
        assertEquals(4, response.getMessages().size());
        assertEquals("MODERATOR", response.getMessages().get(0).getSpeakerAgent());
        assertEquals("PRO", response.getMessages().get(1).getSpeakerAgent());
        assertEquals("CON", response.getMessages().get(2).getSpeakerAgent());
        assertEquals("SYNTHESIS", response.getMessages().get(3).getSpeakerAgent());
        assertTrue(response.getMessages().stream().allMatch(message -> Long.valueOf(100L).equals(message.getSessionId())));
        assertTrue(response.getMessages().stream().allMatch(message -> Long.valueOf(1L).equals(message.getTargetKnowledgePointId())));
        assertTrue(response.getMessages().stream().allMatch(message -> message.getRoundNo() != null));
        assertEquals("AI 简化输出综合结论。", response.getSynthesisConclusion());
        assertEquals("进入资源生成", response.getNextAction());
    }

    /**
     * AI 将 message 字符串字段返回为数组时应归一化为文本，避免 JSON 解析失败。
     */
    @Test
    void enabledAiDiscussionArrayMessageFieldsShouldNormalizeToText() {
        CountingAiChatClient aiChatClient = new CountingAiChatClient();
        aiChatClient.setContent("""
                {
                  "sessionId": 100,
                  "targetKnowledgePointId": 1,
                  "skipped": false,
                  "discussionFocus": ["合力方向为什么决定加速度方向"],
                  "messages": [
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":["合力方向为什么决定加速度方向"],"roundNo":1,"speakerAgent":"MODERATOR","messageType":"DISCUSSION_BRIEF","argumentTitle":["引导","问题"],"argumentContent":["明确讨论问题"],"evidence":["规划焦点","F=ma"],"misconceptionTarget":["FORCE_ACCELERATION_DIRECTION_CONFUSION"],"studentIntervention":["学生判断合力方向"],"synthesisConclusion":"","nextAction":["正方解释"]},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":["合力方向为什么决定加速度方向"],"roundNo":1,"speakerAgent":"PRO","messageType":"THESIS_ARGUMENT","argumentTitle":"正方","argumentContent":"合力决定加速度。","evidence":["F=ma"],"misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生复述公式","synthesisConclusion":"","nextAction":"反方质疑"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":["合力方向为什么决定加速度方向"],"roundNo":1,"speakerAgent":"CON","messageType":"COUNTER_ARGUMENT","argumentTitle":"反方","argumentContent":"速度方向不能替代加速度方向。","evidence":["误区标签"],"misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生区分速度加速度","synthesisConclusion":"","nextAction":"综合"},
                    {"sessionId":100,"targetKnowledgePointId":1,"discussionFocus":["合力方向为什么决定加速度方向"],"roundNo":2,"speakerAgent":"SYNTHESIS","messageType":"SYNTHESIS_ARGUMENT","argumentTitle":"综合","argumentContent":"先求合力，再判断加速度方向。","evidence":["综合讨论"],"misconceptionTarget":"FORCE_ACCELERATION_DIRECTION_CONFUSION","studentIntervention":"学生完成练习","synthesisConclusion":["AI 数组字段综合结论。"],"nextAction":"进入资源生成"}
                  ],
                  "synthesisConclusion": "AI 数组字段综合结论。",
                  "nextAction": "进入资源生成"
                }
                """);
        AiDiscussionProvider provider = newProvider(true, true, aiChatClient);

        StructuredDiscussionResultResponse response = provider.generate(learningPlan(), diagnosis());

        assertEquals(1, aiChatClient.getCallCount());
        assertEquals(4, response.getMessages().size());
        assertTrue(response.getMessages().get(0).getEvidence().contains("F=ma"));
        assertEquals("AI 数组字段综合结论。", response.getSynthesisConclusion());
    }

    private AiDiscussionProvider newProvider(boolean enabled,
                                             boolean discussionEnabled,
                                             CountingAiChatClient aiChatClient) {
        AiProperties aiProperties = new AiProperties();
        aiProperties.setEnabled(enabled);
        aiProperties.setDiscussionEnabled(discussionEnabled);
        aiProperties.setProvider("deepseek");
        aiProperties.setTemperature(0.2D);
        aiProperties.setFallbackEnabled(true);
        return new AiDiscussionProvider(
                aiProperties,
                aiChatClient,
                new RuleBasedDiscussionProvider(),
                new ObjectMapper()
        );
    }

    private com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse learningPlan() {
        com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse exercisePlan =
                new com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse();
        exercisePlan.setItemCount(5);
        exercisePlan.setDifficultyLevel("MEDIUM");
        exercisePlan.setPracticeGoal("围绕误区进行纠偏巩固");

        com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse response =
                new com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse();
        response.setSessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setSessionGoal("围绕牛顿第二定律误区完成一次结构化深度讨论");
        response.setPathType("MISCONCEPTION_DISCUSSION");
        response.setPrerequisiteRepairItems(List.of("速度与加速度区分"));
        response.setDiscussionFocus(List.of("加速度方向为什么由合力方向决定而不是由速度方向决定"));
        response.setResourceRequirements(List.of("牛顿第二定律误区对比材料"));
        response.setExercisePlan(exercisePlan);
        response.setNeedDiscussion(true);
        response.setEstimatedMinutes(30);
        response.setPlanningReason("测试规划");
        return response;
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
                throw new IllegalStateException("模拟 AI 讨论失败");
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
