package com.zhixueban.socrates.session.practice.provider.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.ai.util.AiJsonContentExtractor;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.model.enums.ItemTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.ExerciseOptionResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.provider.ExerciseProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * AI 练习生成 Provider。
 *
 * <p>AI 只负责生成 exercise_item，不参与判题、练习记录或反思报告生成。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiExerciseProvider implements ExerciseProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "exercise";

    /**
     * MVP 练习题数量上限。
     */
    private static final int MAX_ITEM_COUNT = 3;

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiExerciseProvider.class);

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
    private final RuleBasedExerciseProvider ruleBasedExerciseProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiExerciseProvider(AiProperties aiProperties,
                              AiChatClient aiChatClient,
                              RuleBasedExerciseProvider ruleBasedExerciseProvider,
                              ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedExerciseProvider = ruleBasedExerciseProvider;
        this.objectMapper = objectMapper;
    }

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
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        if (!aiProperties.isEnabled() || !aiProperties.isExerciseEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_EXERCISE_ENABLED=false");
            LOGGER.info("AI 练习生成未启用，使用规则化 ExerciseProvider");
            return ruleBasedExerciseProvider.generate(diagnosisResult, learningPlan, discussionResult, resourceBundle);
        }
        try {
            List<StructuredExerciseItemResponse> items = generateByAi(diagnosisResult, learningPlan, discussionResult, resourceBundle);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 练习生成成功，provider={}，sessionId={}，itemCount={}",
                    aiProperties.getProvider(), resourceBundle.getSessionId(), items.size());
            return items;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 练习生成失败，自动回退规则化 ExerciseProvider，sessionId={}，reason={}",
                    resourceBundle.getSessionId(), exception.getMessage());
            return ruleBasedExerciseProvider.generate(diagnosisResult, learningPlan, discussionResult, resourceBundle);
        }
    }

    private List<StructuredExerciseItemResponse> generateByAi(StructuredDiagnosisResultResponse diagnosisResult,
                                                              StructuredLearningPlanResponse learningPlan,
                                                              StructuredDiscussionResultResponse discussionResult,
                                                              StructuredResourceBundleResponse resourceBundle) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(diagnosisResult, learningPlan, discussionResult, resourceBundle));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        LOGGER.info("AI 练习生成原始响应摘要，sessionId={}，responseLength={}",
                resourceBundle.getSessionId(), content == null ? 0 : content.length());
        List<StructuredExerciseItemResponse> items = readExerciseItems(content);
        normalizeExerciseItems(items, diagnosisResult, learningPlan, resourceBundle);
        validateExerciseItems(items, diagnosisResult, learningPlan, resourceBundle);
        fillCreatedAt(items);
        LOGGER.info("AI 练习题 JSON 解析与字段校验通过，sessionId={}，itemCount={}",
                resourceBundle.getSessionId(), items.size());
        return items;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础练习题生成 Agent。
                AI 只能生成 exercise_item，不能生成 exercise_record，不能判题，不能生成 reflection_report。
                你必须只输出 JSON 数组，不要输出 Markdown，不要输出多余解释。
                题型只允许单选题或判断题，统一使用 questionType=CHOICE。
                每道题必须包含：
                sessionId, targetKnowledgePointId, resourceBundleId, questionType, difficultyLevel,
                questionStem, options, correctAnswer, explanation, misconceptionTarget, createdAt。
                options 中每个选项必须包含 optionCode 与 optionText。
                correctAnswer 必须等于某个 options.optionCode。
                """;
    }

    private String buildUserPrompt(StructuredDiagnosisResultResponse diagnosisResult,
                                   StructuredLearningPlanResponse learningPlan,
                                   StructuredDiscussionResultResponse discussionResult,
                                   StructuredResourceBundleResponse resourceBundle) {
        int targetItemCount = resolveTargetItemCount(learningPlan);
        return """
                当前学科：高中物理
                当前模块：力学基础
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                诊断误区：%s
                掌握度：%s
                练习难度：%s
                题型限制：单选题或判断题，questionType 固定为 CHOICE
                题目数量要求：生成 %s 道题，不要超过 %s 道
                correctAnswer 格式要求：必须是 options 中已有 optionCode，例如 A、B、C、D
                
                学习规划 JSON：
                %s
                
                深度讨论综合结论：
                %s
                
                资源包内容 JSON：
                %s
                
                输出要求：
                1. 只输出 JSON 数组。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. 每题必须保留 sessionId=%s。
                5. 每题必须保留 targetKnowledgePointId=%s。
                6. resourceBundleId 当前可输出 null，后端保存时会绑定真实资源包主键。
                7. 每题必须关联 resource_bundle 内容和 misconceptionTags。
                """.formatted(
                diagnosisResult.getMisconceptionTags(),
                diagnosisResult.getMastery(),
                resourceBundle.getDifficultyLevel(),
                targetItemCount,
                targetItemCount,
                writeObject(learningPlan),
                discussionResult == null ? "" : discussionResult.getSynthesisConclusion(),
                writeObject(resourceBundle),
                resourceBundle.getSessionId(),
                diagnosisResult.getTargetKnowledgePointId()
        );
    }

    private List<StructuredExerciseItemResponse> readExerciseItems(String content) {
        try {
            String jsonContent = extractExerciseJson(content);
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            JsonNode itemArrayNode = unwrapExerciseItemsNode(rootNode);
            normalizeExerciseItemsNode(itemArrayNode);
            return objectMapper.readValue(itemArrayNode.toString(), new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 练习题 JSON 解析失败：" + exception.getOriginalMessage(), exception);
        }
    }

    private String extractExerciseJson(String content) {
        try {
            return AiJsonContentExtractor.extractArray(content, "AI 练习题不是纯 JSON 数组");
        } catch (IllegalStateException exception) {
            return AiJsonContentExtractor.extractObject(content, "AI 练习题不是纯 JSON");
        }
    }

    private JsonNode unwrapExerciseItemsNode(JsonNode rootNode) {
        if (rootNode != null && rootNode.isArray()) {
            return rootNode;
        }
        if (rootNode != null && rootNode.has("items") && rootNode.get("items").isArray()) {
            return rootNode.get("items");
        }
        if (rootNode != null && rootNode.has("exerciseItems") && rootNode.get("exerciseItems").isArray()) {
            return rootNode.get("exerciseItems");
        }
        if (rootNode != null && rootNode.has("questions") && rootNode.get("questions").isArray()) {
            return rootNode.get("questions");
        }
        if (rootNode != null && rootNode.has("exercises") && rootNode.get("exercises").isArray()) {
            return rootNode.get("exercises");
        }
        throw new IllegalStateException("AI 练习题不是纯 JSON 数组");
    }

    private void normalizeExerciseItemsNode(JsonNode itemArrayNode) {
        if (!itemArrayNode.isArray()) {
            return;
        }
        for (JsonNode itemNode : itemArrayNode) {
            if (itemNode instanceof ObjectNode itemObjectNode) {
                normalizeExerciseItemNode(itemObjectNode);
            }
        }
    }

    private void normalizeExerciseItemNode(ObjectNode itemObjectNode) {
        normalizeTextFieldAlias(itemObjectNode, "questionType", "type");
        normalizeTextFieldAlias(itemObjectNode, "questionType", "itemType");
        normalizeTextFieldAlias(itemObjectNode, "difficultyLevel", "difficulty");
        normalizeTextFieldAlias(itemObjectNode, "difficultyLevel", "difficulty_level");
        normalizeTextFieldAlias(itemObjectNode, "questionStem", "stem");
        normalizeTextFieldAlias(itemObjectNode, "questionStem", "question");
        normalizeTextFieldAlias(itemObjectNode, "questionStem", "content");
        normalizeTextFieldAlias(itemObjectNode, "correctAnswer", "answer");
        normalizeTextFieldAlias(itemObjectNode, "correctAnswer", "correctOption");
        normalizeTextFieldAlias(itemObjectNode, "explanation", "analysis");
        normalizeTextFieldAlias(itemObjectNode, "explanation", "解析");
        normalizeTextFieldAlias(itemObjectNode, "misconceptionTarget", "misconceptionTag");
        normalizeTextFieldAlias(itemObjectNode, "misconceptionTarget", "misconception");
        normalizeQuestionType(itemObjectNode);
        normalizeOptions(itemObjectNode);
        normalizeExerciseTextFieldValues(itemObjectNode);
        removeBlankDateTime(itemObjectNode, "createdAt");
    }

    private void normalizeTextFieldAlias(ObjectNode objectNode,
                                         String targetField,
                                         String sourceField) {
        if (!objectNode.has(targetField) && objectNode.has(sourceField)) {
            objectNode.set(targetField, objectNode.get(sourceField));
        }
    }

    private void normalizeQuestionType(ObjectNode itemObjectNode) {
        JsonNode questionTypeNode = itemObjectNode.get("questionType");
        if (questionTypeNode == null || !questionTypeNode.isTextual()) {
            return;
        }
        String questionType = questionTypeNode.asText().trim().toUpperCase();
        if ("SINGLE_CHOICE".equals(questionType)
                || "MULTIPLE_CHOICE".equals(questionType)
                || "TRUE_FALSE".equals(questionType)
                || "JUDGEMENT".equals(questionType)
                || "判断题".equals(questionTypeNode.asText().trim())
                || "单选题".equals(questionTypeNode.asText().trim())) {
            itemObjectNode.put("questionType", ItemTypeEnum.CHOICE.name());
        }
    }

    private void normalizeOptions(ObjectNode itemObjectNode) {
        JsonNode optionsNode = itemObjectNode.get("options");
        if (optionsNode == null) {
            return;
        }
        if (optionsNode.isObject()) {
            ArrayNode optionArrayNode = objectMapper.createArrayNode();
            optionsNode.fields().forEachRemaining(entry -> {
                ObjectNode optionObjectNode = objectMapper.createObjectNode();
                optionObjectNode.put("optionCode", entry.getKey());
                optionObjectNode.put("optionText", entry.getValue().asText());
                optionArrayNode.add(optionObjectNode);
            });
            itemObjectNode.set("options", optionArrayNode);
            return;
        }
        if (optionsNode.isArray()) {
            ArrayNode normalizedOptionArrayNode = objectMapper.createArrayNode();
            int optionIndex = 0;
            for (JsonNode optionNode : optionsNode) {
                if (optionNode instanceof ObjectNode optionObjectNode) {
                    normalizeTextFieldAlias(optionObjectNode, "optionCode", "code");
                    normalizeTextFieldAlias(optionObjectNode, "optionCode", "label");
                    normalizeTextFieldAlias(optionObjectNode, "optionText", "text");
                    normalizeTextFieldAlias(optionObjectNode, "optionText", "content");
                    normalizedOptionArrayNode.add(optionObjectNode);
                } else if (optionNode.isTextual()) {
                    ObjectNode optionObjectNode = objectMapper.createObjectNode();
                    optionObjectNode.put("optionCode", String.valueOf((char) ('A' + optionIndex)));
                    optionObjectNode.put("optionText", optionNode.asText());
                    normalizedOptionArrayNode.add(optionObjectNode);
                }
                optionIndex++;
            }
            itemObjectNode.set("options", normalizedOptionArrayNode);
        }
    }

    private void normalizeTextFieldValue(ObjectNode objectNode,
                                         String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode != null && !fieldNode.isTextual() && !fieldNode.isNull()) {
            objectNode.put(fieldName, fieldNode.toString());
        }
    }

    private void normalizeExerciseTextFieldValues(ObjectNode itemObjectNode) {
        normalizeTextFieldValue(itemObjectNode, "questionType");
        normalizeTextFieldValue(itemObjectNode, "difficultyLevel");
        normalizeTextFieldValue(itemObjectNode, "questionStem");
        normalizeTextFieldValue(itemObjectNode, "correctAnswer");
        normalizeTextFieldValue(itemObjectNode, "explanation");
        normalizeTextFieldValue(itemObjectNode, "misconceptionTarget");
        JsonNode optionsNode = itemObjectNode.get("options");
        if (optionsNode != null && optionsNode.isArray()) {
            for (JsonNode optionNode : optionsNode) {
                if (optionNode instanceof ObjectNode optionObjectNode) {
                    normalizeTextFieldValue(optionObjectNode, "optionCode");
                    normalizeTextFieldValue(optionObjectNode, "optionText");
                }
            }
        }
    }

    private void removeBlankDateTime(ObjectNode objectNode,
                                     String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode != null && fieldNode.isTextual() && fieldNode.asText().isBlank()) {
            objectNode.remove(fieldName);
        }
    }

    private void validateExerciseItems(List<StructuredExerciseItemResponse> items,
                                       StructuredDiagnosisResultResponse diagnosisResult,
                                       StructuredLearningPlanResponse learningPlan,
                                       StructuredResourceBundleResponse resourceBundle) {
        int targetItemCount = resolveTargetItemCount(learningPlan);
        if (items == null || items.isEmpty()) {
            throw new IllegalStateException("AI 练习题为空");
        }
        if (items.size() != targetItemCount) {
            throw new IllegalStateException("AI 练习题数量未匹配 learning_plan.exercisePlan 控制数量");
        }
        for (StructuredExerciseItemResponse item : items) {
            requireEquals(item.getSessionId(), resourceBundle.getSessionId(), "sessionId");
            requireEquals(item.getTargetKnowledgePointId(), diagnosisResult.getTargetKnowledgePointId(), "targetKnowledgePointId");
            requireText(item.getQuestionType(), "questionType");
            if (!ItemTypeEnum.CHOICE.name().equals(item.getQuestionType())) {
                throw new IllegalStateException("AI 练习题只允许 CHOICE 题型");
            }
            requireText(item.getDifficultyLevel(), "difficultyLevel");
            requireText(item.getQuestionStem(), "questionStem");
            requireText(item.getCorrectAnswer(), "correctAnswer");
            requireText(item.getExplanation(), "explanation");
            requireText(item.getMisconceptionTarget(), "misconceptionTarget");
            validateOptions(item);
        }
    }

    private void normalizeExerciseItems(List<StructuredExerciseItemResponse> items,
                                        StructuredDiagnosisResultResponse diagnosisResult,
                                        StructuredLearningPlanResponse learningPlan,
                                        StructuredResourceBundleResponse resourceBundle) {
        if (items == null) {
            return;
        }
        String defaultMisconceptionTarget = resolveDefaultMisconceptionTarget(diagnosisResult);
        String defaultDifficultyLevel = isBlank(resourceBundle.getDifficultyLevel()) ? "STANDARD" : resourceBundle.getDifficultyLevel();
        for (StructuredExerciseItemResponse item : items) {
            if (item.getSessionId() == null) {
                item.setSessionId(resourceBundle.getSessionId());
            }
            if (item.getTargetKnowledgePointId() == null) {
                item.setTargetKnowledgePointId(diagnosisResult.getTargetKnowledgePointId());
            }
            if (isBlank(item.getQuestionType())) {
                item.setQuestionType(ItemTypeEnum.CHOICE.name());
            }
            item.setQuestionType(normalizeQuestionTypeValue(item.getQuestionType()));
            if (isBlank(item.getDifficultyLevel())) {
                item.setDifficultyLevel(defaultDifficultyLevel);
            }
            if (isBlank(item.getExplanation())) {
                item.setExplanation("依据资源包和牛顿第二定律：先判断合力，再判断加速度方向。");
            }
            if (isBlank(item.getMisconceptionTarget())) {
                item.setMisconceptionTarget(defaultMisconceptionTarget);
            }
            normalizeOptionValues(item);
            normalizeCorrectAnswer(item);
        }
    }

    private String normalizeQuestionTypeValue(String questionType) {
        if (questionType == null) {
            return ItemTypeEnum.CHOICE.name();
        }
        String normalizedQuestionType = questionType.trim().toUpperCase();
        if ("SINGLE_CHOICE".equals(normalizedQuestionType)
                || "MULTIPLE_CHOICE".equals(normalizedQuestionType)
                || "TRUE_FALSE".equals(normalizedQuestionType)
                || "JUDGEMENT".equals(normalizedQuestionType)
                || "判断题".equals(questionType.trim())
                || "单选题".equals(questionType.trim())) {
            return ItemTypeEnum.CHOICE.name();
        }
        return normalizedQuestionType;
    }

    private void normalizeOptionValues(StructuredExerciseItemResponse item) {
        if (item.getOptions() == null) {
            return;
        }
        char nextOptionCode = 'A';
        for (ExerciseOptionResponse option : item.getOptions()) {
            if (isBlank(option.getOptionCode())) {
                option.setOptionCode(String.valueOf(nextOptionCode));
            }
            option.setOptionCode(option.getOptionCode().trim().toUpperCase());
            if (!isBlank(option.getOptionCode())) {
                nextOptionCode = (char) (option.getOptionCode().charAt(0) + 1);
            }
        }
    }

    private void normalizeCorrectAnswer(StructuredExerciseItemResponse item) {
        if (isBlank(item.getCorrectAnswer()) || item.getOptions() == null) {
            return;
        }
        String normalizedAnswer = item.getCorrectAnswer().trim().toUpperCase()
                .replace("选项", "")
                .replace("答案", "")
                .replace("：", "")
                .replace(":", "")
                .trim();
        for (ExerciseOptionResponse option : item.getOptions()) {
            if (isBlank(option.getOptionCode())) {
                continue;
            }
            String optionCode = option.getOptionCode().trim().toUpperCase();
            if (normalizedAnswer.equals(optionCode)
                    || normalizedAnswer.startsWith(optionCode)
                    || item.getCorrectAnswer().trim().equals(option.getOptionText())) {
                item.setCorrectAnswer(optionCode);
                return;
            }
        }
        item.setCorrectAnswer(normalizedAnswer);
    }

    private String resolveDefaultMisconceptionTarget(StructuredDiagnosisResultResponse diagnosisResult) {
        if (diagnosisResult.getMisconceptionTags() != null && !diagnosisResult.getMisconceptionTags().isEmpty()) {
            return diagnosisResult.getMisconceptionTags().get(0);
        }
        return "GENERAL_MISCONCEPTION";
    }

    private void validateOptions(StructuredExerciseItemResponse item) {
        if (item.getOptions() == null || item.getOptions().size() < 2) {
            throw new IllegalStateException("AI 练习题 options 至少需要 2 个选项");
        }
        boolean matchedCorrectAnswer = false;
        for (ExerciseOptionResponse option : item.getOptions()) {
            requireText(option.getOptionCode(), "options.optionCode");
            requireText(option.getOptionText(), "options.optionText");
            if (option.getOptionCode().equalsIgnoreCase(item.getCorrectAnswer())) {
                matchedCorrectAnswer = true;
            }
        }
        if (!matchedCorrectAnswer) {
            throw new IllegalStateException("AI 练习题 correctAnswer 不在 options 中");
        }
    }

    private void fillCreatedAt(List<StructuredExerciseItemResponse> items) {
        for (StructuredExerciseItemResponse item : items) {
            if (item.getCreatedAt() == null) {
                item.setCreatedAt(LocalDateTime.now());
            }
        }
    }

    private int resolveTargetItemCount(StructuredLearningPlanResponse learningPlan) {
        int plannedCount = learningPlan.getExercisePlan() == null || learningPlan.getExercisePlan().getItemCount() == null
                ? 1
                : learningPlan.getExercisePlan().getItemCount();
        return Math.max(1, Math.min(MAX_ITEM_COUNT, plannedCount));
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 练习 Prompt 序列化失败", exception);
        }
    }

    private void requireEquals(Long actual,
                               Long expected,
                               String fieldName) {
        if (actual == null || !actual.equals(expected)) {
            throw new IllegalStateException("AI 练习题 " + fieldName + " 不匹配");
        }
    }

    private void requireText(String value,
                             String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("AI 练习题缺少 " + fieldName);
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
