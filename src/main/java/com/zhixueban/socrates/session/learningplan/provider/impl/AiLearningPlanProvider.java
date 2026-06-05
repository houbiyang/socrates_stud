package com.zhixueban.socrates.session.learningplan.provider.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.ai.util.AiJsonContentExtractor;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.LearningPlanProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AI 学习规划 Provider。
 *
 * <p>仅在 AI_ENABLED=true 且供应商配置可用时尝试 AI；任何异常或结构校验失败都会回退规则化规划。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiLearningPlanProvider implements LearningPlanProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "learningPlan";

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiLearningPlanProvider.class);

    /**
     * AI 配置。
     */
    private final AiProperties aiProperties;

    /**
     * AI 客户端。
     */
    private final AiChatClient aiChatClient;

    /**
     * 规则化兜底 Provider。
     */
    private final RuleBasedLearningPlanProvider ruleBasedLearningPlanProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiLearningPlanProvider(AiProperties aiProperties,
                                  AiChatClient aiChatClient,
                                  RuleBasedLearningPlanProvider ruleBasedLearningPlanProvider,
                                  ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedLearningPlanProvider = ruleBasedLearningPlanProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据诊断结果生成学习规划。
     *
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化学习规划
     */
    @Override
    public StructuredLearningPlanResponse generate(StructuredDiagnosisResultResponse diagnosisResult) {
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        if (!aiProperties.isEnabled() || !aiProperties.isLearningPlanEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_LEARNING_PLAN_ENABLED=false");
            LOGGER.info("AI 学习规划未启用，使用规则化 LearningPlanProvider");
            return ruleBasedLearningPlanProvider.generate(diagnosisResult);
        }
        try {
            StructuredLearningPlanResponse aiPlan = generateByAi(diagnosisResult);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 学习规划生成成功，provider={}，sessionId={}",
                    aiProperties.getProvider(), diagnosisResult.getStudySessionId());
            return aiPlan;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 学习规划生成失败，自动回退规则化 LearningPlanProvider，sessionId={}，reason={}",
                    diagnosisResult.getStudySessionId(), exception.getMessage());
            return ruleBasedLearningPlanProvider.generate(diagnosisResult);
        }
    }

    private StructuredLearningPlanResponse generateByAi(StructuredDiagnosisResultResponse diagnosisResult) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(diagnosisResult));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        StructuredLearningPlanResponse learningPlan = readLearningPlan(content);
        validateLearningPlan(learningPlan, diagnosisResult);
        return learningPlan;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础学习规划 Agent。
                当前只服务单学生、单学习会话，目标知识点优先围绕牛顿第二定律。
                你必须只输出 JSON，不要输出 Markdown，不要输出多余解释。
                JSON 字段必须包含：
                sessionId, targetKnowledgePointId, sessionGoal, pathType,
                prerequisiteRepairItems, discussionFocus, resourceRequirements,
                exercisePlan, needDiscussion, estimatedMinutes, planningReason。
                exercisePlan 必须包含 itemCount, difficultyLevel, practiceGoal。
                pathType 只能使用 PREREQUISITE_REPAIR、MISCONCEPTION_DISCUSSION、ADVANCED_PRACTICE。
                needDiscussion 必须由掌握度、误区标签和诊断结论共同决定。
                discussionFocus 必须能直接作为后续深度讨论模块输入。
                resourceRequirements 必须能直接作为后续资源生成模块输入。
                """;
    }

    private String buildUserPrompt(StructuredDiagnosisResultResponse diagnosisResult) {
        return """
                当前学科：高中物理
                当前模块：力学基础
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                请基于以下结构化诊断结果生成学习规划。
                诊断结果 JSON：
                %s
                
                输出要求：
                1. 只输出 JSON。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. 必须保留 sessionId=%s。
                5. 必须保留 targetKnowledgePointId=%s。
                6. mastery < 0.35 时优先补前序知识。
                7. 0.35 <= mastery <= 0.8 且 misconceptionTags 非空时进入深度讨论。
                8. mastery > 0.8 时进入进阶练习建议。
                """.formatted(writeDiagnosisResult(diagnosisResult),
                diagnosisResult.getStudySessionId(),
                diagnosisResult.getTargetKnowledgePointId());
    }

    private String writeDiagnosisResult(StructuredDiagnosisResultResponse diagnosisResult) {
        try {
            return objectMapper.writeValueAsString(diagnosisResult);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("诊断结果序列化失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String content) {
        String jsonContent = AiJsonContentExtractor.extractObject(content, "AI 学习规划不是纯 JSON");
        try {
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            JsonNode learningPlanNode = unwrapLearningPlanNode(rootNode);
            normalizeLearningPlanNode(learningPlanNode);
            return objectMapper.treeToValue(learningPlanNode, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 学习规划 JSON 解析失败：" + exception.getOriginalMessage(), exception);
        }
    }

    private JsonNode unwrapLearningPlanNode(JsonNode rootNode) {
        if (rootNode != null && rootNode.has("learningPlan") && rootNode.get("learningPlan").isObject()) {
            return rootNode.get("learningPlan");
        }
        if (rootNode != null && rootNode.has("plan") && rootNode.get("plan").isObject()) {
            return rootNode.get("plan");
        }
        return rootNode;
    }

    private void normalizeLearningPlanNode(JsonNode learningPlanNode) {
        if (!(learningPlanNode instanceof ObjectNode objectNode)) {
            return;
        }
        normalizeTextArray(objectNode, "prerequisiteRepairItems");
        normalizeTextArray(objectNode, "discussionFocus");
        normalizeTextArray(objectNode, "resourceRequirements");
        normalizeExercisePlan(objectNode);
    }

    private void normalizeTextArray(ObjectNode objectNode,
                                    String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode == null || fieldNode.isArray()) {
            return;
        }
        ArrayNode arrayNode = objectMapper.createArrayNode();
        if (fieldNode.isTextual()) {
            arrayNode.add(fieldNode.asText());
        } else if (fieldNode.isObject()) {
            arrayNode.add(fieldNode.toString());
        }
        objectNode.set(fieldName, arrayNode);
    }

    private void normalizeExercisePlan(ObjectNode objectNode) {
        JsonNode exercisePlanNode = objectNode.get("exercisePlan");
        if (exercisePlanNode == null || exercisePlanNode.isObject()) {
            return;
        }
        ObjectNode normalizedExercisePlan = objectMapper.createObjectNode();
        if (exercisePlanNode.isTextual()) {
            normalizedExercisePlan.put("itemCount", 2);
            normalizedExercisePlan.put("difficultyLevel", "MEDIUM");
            normalizedExercisePlan.put("practiceGoal", exercisePlanNode.asText());
        }
        objectNode.set("exercisePlan", normalizedExercisePlan);
    }

    private void validateLearningPlan(StructuredLearningPlanResponse learningPlan,
                                      StructuredDiagnosisResultResponse diagnosisResult) {
        if (learningPlan == null) {
            throw new IllegalStateException("AI 学习规划为空");
        }
        requireEquals(learningPlan.getSessionId(), diagnosisResult.getStudySessionId(), "sessionId");
        requireEquals(learningPlan.getTargetKnowledgePointId(), diagnosisResult.getTargetKnowledgePointId(), "targetKnowledgePointId");
        requireText(learningPlan.getSessionGoal(), "sessionGoal");
        requireText(learningPlan.getPathType(), "pathType");
        requireAllowedPathType(learningPlan.getPathType());
        requireList(learningPlan.getDiscussionFocus(), "discussionFocus");
        requireList(learningPlan.getResourceRequirements(), "resourceRequirements");
        requireExercisePlan(learningPlan.getExercisePlan());
        if (learningPlan.getNeedDiscussion() == null) {
            throw new IllegalStateException("AI 学习规划缺少 needDiscussion");
        }
        if (learningPlan.getEstimatedMinutes() == null || learningPlan.getEstimatedMinutes() <= 0) {
            throw new IllegalStateException("AI 学习规划 estimatedMinutes 无效");
        }
        requireText(learningPlan.getPlanningReason(), "planningReason");
    }

    private void requireEquals(Long actual,
                               Long expected,
                               String fieldName) {
        if (actual == null || !actual.equals(expected)) {
            throw new IllegalStateException("AI 学习规划 " + fieldName + " 不匹配");
        }
    }

    private void requireText(String value,
                             String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("AI 学习规划缺少 " + fieldName);
        }
    }

    private void requireAllowedPathType(String pathType) {
        List<String> allowedPathTypes = List.of("PREREQUISITE_REPAIR", "MISCONCEPTION_DISCUSSION", "ADVANCED_PRACTICE");
        if (!allowedPathTypes.contains(pathType)) {
            throw new IllegalStateException("AI 学习规划 pathType 不合法");
        }
    }

    private void requireList(List<String> values,
                             String fieldName) {
        if (values == null || values.isEmpty()) {
            throw new IllegalStateException("AI 学习规划缺少 " + fieldName);
        }
    }

    private void requireExercisePlan(LearningPlanExercisePlanResponse exercisePlan) {
        if (exercisePlan == null) {
            throw new IllegalStateException("AI 学习规划缺少 exercisePlan");
        }
        if (exercisePlan.getItemCount() == null || exercisePlan.getItemCount() <= 0) {
            throw new IllegalStateException("AI 学习规划 exercisePlan.itemCount 无效");
        }
        requireText(exercisePlan.getDifficultyLevel(), "exercisePlan.difficultyLevel");
        requireText(exercisePlan.getPracticeGoal(), "exercisePlan.practiceGoal");
    }

    private Double resolveTemperature() {
        return aiProperties.getTemperature() == null ? 0.2D : aiProperties.getTemperature();
    }

    private String resolveConfiguredModel() {
        if ("kimi".equalsIgnoreCase(aiProperties.getProvider())) {
            return aiProperties.getKimi() == null ? "" : aiProperties.getKimi().getModel();
        }
        return aiProperties.getDeepseek() == null ? "" : aiProperties.getDeepseek().getModel();
    }
}
