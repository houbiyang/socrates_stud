package com.zhixueban.socrates.session.resource.provider.impl;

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
import com.zhixueban.socrates.model.enums.ResourceBundleTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 资源生成 Provider。
 *
 * <p>只有 AI_ENABLED 与 AI_RESOURCE_ENABLED 同时开启时才尝试 AI；失败时回退规则化资源生成。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiResourceProvider implements ResourceProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "resource";

    /**
     * 最大资源审核返工次数。
     */
    private static final int MAX_RETRY_COUNT = 2;

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiResourceProvider.class);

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
    private final RuleBasedResourceProvider ruleBasedResourceProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiResourceProvider(AiProperties aiProperties,
                              AiChatClient aiChatClient,
                              RuleBasedResourceProvider ruleBasedResourceProvider,
                              ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedResourceProvider = ruleBasedResourceProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据诊断、规划和讨论生成资源包。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param retryCount 当前返工次数
     * @return 结构化资源包
     */
    @Override
    public StructuredResourceBundleResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                     StructuredLearningPlanResponse learningPlan,
                                                     StructuredDiscussionResultResponse discussionResult,
                                                     Integer retryCount) {
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        if (!aiProperties.isEnabled() || !aiProperties.isResourceEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_RESOURCE_ENABLED=false");
            LOGGER.info("AI 资源生成未启用，使用规则化 ResourceProvider");
            return ruleBasedResourceProvider.generate(diagnosisResult, learningPlan, discussionResult, retryCount);
        }
        try {
            StructuredResourceBundleResponse resourceBundle = generateByAi(diagnosisResult, learningPlan, discussionResult, retryCount);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 资源生成成功，provider={}，sessionId={}",
                    aiProperties.getProvider(), diagnosisResult.getStudySessionId());
            return resourceBundle;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 资源生成失败，自动回退规则化 ResourceProvider，sessionId={}，reason={}",
                    diagnosisResult.getStudySessionId(), exception.getMessage());
            return ruleBasedResourceProvider.generate(diagnosisResult, learningPlan, discussionResult, retryCount);
        }
    }

    private StructuredResourceBundleResponse generateByAi(StructuredDiagnosisResultResponse diagnosisResult,
                                                          StructuredLearningPlanResponse learningPlan,
                                                          StructuredDiscussionResultResponse discussionResult,
                                                          Integer retryCount) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(diagnosisResult, learningPlan, discussionResult, retryCount));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        LOGGER.info("AI 资源生成原始响应摘要，sessionId={}，responseLength={}",
                diagnosisResult.getStudySessionId(), content == null ? 0 : content.length());
        StructuredResourceBundleResponse resourceBundle = readResourceBundle(content);
        fillResourceBundleDefaults(resourceBundle, diagnosisResult, learningPlan, discussionResult, retryCount);
        validateResourceBundle(resourceBundle, diagnosisResult, discussionResult, retryCount);
        LOGGER.info("AI 资源包 JSON 解析与字段校验通过，sessionId={}，title={}，retryCount={}",
                resourceBundle.getSessionId(), resourceBundle.getTitle(), resourceBundle.getRetryCount());
        if (resourceBundle.getCreatedAt() == null) {
            resourceBundle.setCreatedAt(LocalDateTime.now());
        }
        return resourceBundle;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础资源生成 Agent。
                当前只服务单学生、单学习会话，目标知识点优先围绕牛顿第二定律。
                你必须只输出 JSON，不要输出 Markdown，不要输出多余解释。
                输出 JSON 字段必须包含：
                sessionId, targetKnowledgePointId, title, explanation, conceptMap,
                misconceptionCorrection, discussionSummary, resourceType, difficultyLevel,
                reviewStatus, reviewIssues, retryCount, createdAt。
                资源内容必须关联诊断误区、学习规划和讨论综合结论。
                资源必须能作为后续 exercise_item 生成输入。
                reviewStatus 默认使用 PENDING。
                retryCount 必须使用输入的当前返工次数，且不能超过 2。
                """;
    }

    private String buildUserPrompt(StructuredDiagnosisResultResponse diagnosisResult,
                                   StructuredLearningPlanResponse learningPlan,
                                   StructuredDiscussionResultResponse discussionResult,
                                   Integer retryCount) {
        return """
                当前学科：高中物理
                当前模块：力学基础
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                当前返工次数：%s
                
                诊断结果 JSON：
                %s
                
                学习规划 JSON：
                %s
                
                discussionFocus：
                %s
                
                讨论综合结论：
                %s
                
                resourceRequirements：
                %s
                
                输出要求：
                1. 只输出 JSON。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. 必须保留 sessionId=%s。
                5. 必须保留 targetKnowledgePointId=%s。
                6. misconceptionTags 非空时，misconceptionCorrection 必须非空。
                7. discussion_turn 有综合结论时，discussionSummary 必须非空。
                """.formatted(
                retryCount == null ? 0 : retryCount,
                writeObject(diagnosisResult),
                writeObject(learningPlan),
                learningPlan.getDiscussionFocus(),
                discussionResult == null ? "" : discussionResult.getSynthesisConclusion(),
                learningPlan.getResourceRequirements(),
                diagnosisResult.getStudySessionId(),
                diagnosisResult.getTargetKnowledgePointId()
        );
    }

    private StructuredResourceBundleResponse readResourceBundle(String content) {
        String jsonContent = AiJsonContentExtractor.extractObject(content, "AI 资源包不是纯 JSON");
        try {
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            JsonNode resourceNode = unwrapResourceNode(rootNode);
            normalizeResourceNode(resourceNode);
            return objectMapper.treeToValue(resourceNode, StructuredResourceBundleResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 资源包 JSON 解析失败：" + exception.getOriginalMessage(), exception);
        }
    }

    private JsonNode unwrapResourceNode(JsonNode rootNode) {
        if (rootNode != null && rootNode.has("resourceBundle") && rootNode.get("resourceBundle").isObject()) {
            return rootNode.get("resourceBundle");
        }
        if (rootNode != null && rootNode.has("resource") && rootNode.get("resource").isObject()) {
            return rootNode.get("resource");
        }
        if (rootNode != null && rootNode.has("bundle") && rootNode.get("bundle").isObject()) {
            return rootNode.get("bundle");
        }
        if (rootNode != null && rootNode.has("result") && rootNode.get("result").isObject()) {
            return rootNode.get("result");
        }
        if (rootNode != null && rootNode.has("data") && rootNode.get("data").isObject()) {
            return rootNode.get("data");
        }
        return rootNode;
    }

    private void normalizeResourceNode(JsonNode resourceNode) {
        if (!(resourceNode instanceof ObjectNode objectNode)) {
            return;
        }
        normalizeTextFieldAlias(objectNode, "title", "resourceTitle");
        normalizeTextFieldAlias(objectNode, "explanation", "content");
        normalizeTextFieldAlias(objectNode, "explanation", "body");
        normalizeTextFieldAlias(objectNode, "explanation", "summary");
        normalizeTextFieldAlias(objectNode, "conceptMap", "concept_map");
        normalizeTextFieldAlias(objectNode, "conceptMap", "conceptMapText");
        normalizeTextFieldAlias(objectNode, "misconceptionCorrection", "misconception_correction");
        normalizeTextFieldAlias(objectNode, "misconceptionCorrection", "correction");
        normalizeTextFieldAlias(objectNode, "discussionSummary", "discussion_summary");
        normalizeTextFieldAlias(objectNode, "discussionSummary", "discussionConclusion");
        normalizeTextFieldAlias(objectNode, "resourceType", "resource_type");
        normalizeTextFieldAlias(objectNode, "difficultyLevel", "difficulty");
        normalizeTextFieldAlias(objectNode, "difficultyLevel", "difficulty_level");
        normalizeTextFieldAlias(objectNode, "reviewStatus", "review_status");
        normalizeTextFieldValue(objectNode, "title");
        normalizeTextFieldValue(objectNode, "explanation");
        normalizeTextFieldValue(objectNode, "conceptMap");
        normalizeTextFieldValue(objectNode, "misconceptionCorrection");
        normalizeTextFieldValue(objectNode, "discussionSummary");
        normalizeTextFieldValue(objectNode, "resourceType");
        normalizeTextFieldValue(objectNode, "difficultyLevel");
        normalizeTextFieldValue(objectNode, "reviewStatus");
        normalizeTextArray(objectNode, "reviewIssues");
        removeBlankDateTime(objectNode, "createdAt");
        removeBlankDateTime(objectNode, "reviewedAt");
    }

    private void normalizeTextFieldAlias(ObjectNode objectNode,
                                         String targetField,
                                         String sourceField) {
        if (!objectNode.has(targetField) && objectNode.has(sourceField)) {
            objectNode.set(targetField, objectNode.get(sourceField));
        }
    }

    private void normalizeTextFieldValue(ObjectNode objectNode,
                                         String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode != null && !fieldNode.isTextual() && !fieldNode.isNull()) {
            objectNode.put(fieldName, fieldNode.toString());
        }
    }

    private void normalizeTextArray(ObjectNode objectNode,
                                    String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode == null || fieldNode.isArray()) {
            return;
        }
        ArrayNode arrayNode = objectMapper.createArrayNode();
        if (fieldNode.isTextual() && !fieldNode.asText().isBlank()) {
            arrayNode.add(fieldNode.asText());
        }
        objectNode.set(fieldName, arrayNode);
    }

    private void removeBlankDateTime(ObjectNode objectNode,
                                     String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode != null && fieldNode.isTextual() && fieldNode.asText().isBlank()) {
            objectNode.remove(fieldName);
        }
    }

    private void fillResourceBundleDefaults(StructuredResourceBundleResponse resourceBundle,
                                            StructuredDiagnosisResultResponse diagnosisResult,
                                            StructuredLearningPlanResponse learningPlan,
                                            StructuredDiscussionResultResponse discussionResult,
                                            Integer retryCount) {
        if (resourceBundle == null) {
            return;
        }
        if (resourceBundle.getSessionId() == null) {
            resourceBundle.setSessionId(diagnosisResult.getStudySessionId());
        }
        if (resourceBundle.getTargetKnowledgePointId() == null) {
            resourceBundle.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
        }
        if (isBlank(resourceBundle.getTitle())) {
            resourceBundle.setTitle("牛顿第二定律 AI 资源包");
        }
        if (isBlank(resourceBundle.getExplanation())) {
            resourceBundle.setExplanation("先完成受力分析，再确定合力，最后用 F=ma 判断加速度方向。");
        }
        if (isBlank(resourceBundle.getConceptMap())) {
            resourceBundle.setConceptMap("受力分析 -> 合力 -> F=ma -> 加速度方向");
        }
        if (isBlank(resourceBundle.getMisconceptionCorrection())) {
            resourceBundle.setMisconceptionCorrection(buildDefaultMisconceptionCorrection(diagnosisResult));
        }
        if (isBlank(resourceBundle.getDiscussionSummary())) {
            resourceBundle.setDiscussionSummary(discussionResult == null ? "" : discussionResult.getSynthesisConclusion());
        }
        if (isBlank(resourceBundle.getResourceType())) {
            resourceBundle.setResourceType(resolveDefaultResourceType(learningPlan));
        } else {
            resourceBundle.setResourceType(normalizeResourceTypeValue(resourceBundle.getResourceType(), learningPlan));
        }
        if (isBlank(resourceBundle.getDifficultyLevel())) {
            resourceBundle.setDifficultyLevel(resolveDefaultDifficultyLevel(diagnosisResult));
        }
        if (isBlank(resourceBundle.getReviewStatus())) {
            resourceBundle.setReviewStatus("PENDING");
        }
        if (resourceBundle.getReviewIssues() == null) {
            resourceBundle.setReviewIssues(List.of());
        }
        resourceBundle.setRetryCount(retryCount == null ? 0 : retryCount);
    }

    private String buildDefaultMisconceptionCorrection(StructuredDiagnosisResultResponse diagnosisResult) {
        if (diagnosisResult.getMisconceptionTags() == null || diagnosisResult.getMisconceptionTags().isEmpty()) {
            return "";
        }
        return "针对误区 " + diagnosisResult.getMisconceptionTags() + "：不要把速度方向直接当作加速度方向，应先求合力再判断加速度。";
    }

    private String resolveDefaultResourceType(StructuredLearningPlanResponse learningPlan) {
        if (learningPlan.getResourceRequirements() != null
                && learningPlan.getResourceRequirements().stream().anyMatch(item -> item.contains("题"))) {
            return ResourceBundleTypeEnum.PRACTICE_SET.name();
        }
        return ResourceBundleTypeEnum.EXPLANATION_NOTE.name();
    }

    private String normalizeResourceTypeValue(String resourceType,
                                              StructuredLearningPlanResponse learningPlan) {
        if (resourceType == null) {
            return resolveDefaultResourceType(learningPlan);
        }
        String normalizedResourceType = resourceType.trim().toUpperCase();
        if (ResourceBundleTypeEnum.DISCUSSION_SUMMARY.name().equals(normalizedResourceType)
                || ResourceBundleTypeEnum.EXPLANATION_NOTE.name().equals(normalizedResourceType)
                || ResourceBundleTypeEnum.PRACTICE_SET.name().equals(normalizedResourceType)) {
            return normalizedResourceType;
        }
        if (normalizedResourceType.contains("PRACTICE")
                || normalizedResourceType.contains("EXERCISE")
                || resourceType.contains("练习")
                || resourceType.contains("习题")) {
            return ResourceBundleTypeEnum.PRACTICE_SET.name();
        }
        if (normalizedResourceType.contains("DISCUSSION")
                || normalizedResourceType.contains("SUMMARY")
                || resourceType.contains("讨论")
                || resourceType.contains("总结")) {
            return ResourceBundleTypeEnum.DISCUSSION_SUMMARY.name();
        }
        if (normalizedResourceType.contains("EXPLANATION")
                || normalizedResourceType.contains("NOTE")
                || resourceType.contains("讲解")
                || resourceType.contains("说明")
                || resourceType.contains("资源")) {
            return ResourceBundleTypeEnum.EXPLANATION_NOTE.name();
        }
        return resolveDefaultResourceType(learningPlan);
    }

    private String resolveDefaultDifficultyLevel(StructuredDiagnosisResultResponse diagnosisResult) {
        double mastery = diagnosisResult.getMastery() == null ? 0D : diagnosisResult.getMastery();
        if (mastery < 0.35D) {
            return "BASIC";
        }
        if (mastery <= 0.8D) {
            return "STANDARD";
        }
        return "ADVANCED";
    }

    private void validateResourceBundle(StructuredResourceBundleResponse resourceBundle,
                                        StructuredDiagnosisResultResponse diagnosisResult,
                                        StructuredDiscussionResultResponse discussionResult,
                                        Integer retryCount) {
        if (resourceBundle == null) {
            throw new IllegalStateException("AI 资源包为空");
        }
        requireEquals(resourceBundle.getSessionId(), diagnosisResult.getStudySessionId(), "sessionId");
        requireEquals(resourceBundle.getTargetKnowledgePointId(), diagnosisResult.getTargetKnowledgePointId(), "targetKnowledgePointId");
        requireText(resourceBundle.getTitle(), "title");
        requireText(resourceBundle.getExplanation(), "explanation");
        requireText(resourceBundle.getConceptMap(), "conceptMap");
        if (diagnosisResult.getMisconceptionTags() != null && !diagnosisResult.getMisconceptionTags().isEmpty()) {
            requireText(resourceBundle.getMisconceptionCorrection(), "misconceptionCorrection");
        }
        if (discussionResult != null && !isBlank(discussionResult.getSynthesisConclusion())) {
            requireText(resourceBundle.getDiscussionSummary(), "discussionSummary");
        }
        requireText(resourceBundle.getResourceType(), "resourceType");
        requireText(resourceBundle.getDifficultyLevel(), "difficultyLevel");
        requireText(resourceBundle.getReviewStatus(), "reviewStatus");
        int expectedRetryCount = retryCount == null ? 0 : retryCount;
        if (resourceBundle.getRetryCount() == null
                || resourceBundle.getRetryCount() < 0
                || resourceBundle.getRetryCount() > MAX_RETRY_COUNT
                || resourceBundle.getRetryCount() != expectedRetryCount) {
            throw new IllegalStateException("AI 资源包 retryCount 无效");
        }
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 资源 Prompt 序列化失败", exception);
        }
    }

    private void requireEquals(Long actual,
                               Long expected,
                               String fieldName) {
        if (actual == null || !actual.equals(expected)) {
            throw new IllegalStateException("AI 资源包 " + fieldName + " 不匹配");
        }
    }

    private void requireText(String value,
                             String fieldName) {
        if (isBlank(value)) {
            throw new IllegalStateException("AI 资源包缺少 " + fieldName);
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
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
