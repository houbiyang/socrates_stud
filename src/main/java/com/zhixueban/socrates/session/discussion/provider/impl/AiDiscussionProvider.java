package com.zhixueban.socrates.session.discussion.provider.impl;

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
import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.DiscussionProvider;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AI 深度讨论 Provider。
 *
 * <p>只有 AI_ENABLED 与 AI_DISCUSSION_ENABLED 同时开启时才尝试 AI；失败时回退规则化讨论。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiDiscussionProvider implements DiscussionProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "discussion";

    /**
     * 最大讨论轮数。
     */
    private static final int MAX_DISCUSSION_ROUND = 2;

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiDiscussionProvider.class);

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
    private final RuleBasedDiscussionProvider ruleBasedDiscussionProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiDiscussionProvider(AiProperties aiProperties,
                                AiChatClient aiChatClient,
                                RuleBasedDiscussionProvider ruleBasedDiscussionProvider,
                                ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedDiscussionProvider = ruleBasedDiscussionProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据学习规划和诊断结果生成深度讨论。
     *
     * @param learningPlan 结构化学习规划
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化讨论结果
     */
    @Override
    public StructuredDiscussionResultResponse generate(StructuredLearningPlanResponse learningPlan,
                                                       StructuredDiagnosisResultResponse diagnosisResult) {
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        if (!aiProperties.isEnabled() || !aiProperties.isDiscussionEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_DISCUSSION_ENABLED=false");
            LOGGER.info("AI 深度讨论未启用，使用规则化 DiscussionProvider");
            return ruleBasedDiscussionProvider.generate(learningPlan, diagnosisResult);
        }
        if (!Boolean.TRUE.equals(learningPlan.getNeedDiscussion())) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "learning_plan.needDiscussion=false");
            LOGGER.info("学习规划不需要深度讨论，使用规则化 DiscussionProvider 生成跳过结果");
            return ruleBasedDiscussionProvider.generate(learningPlan, diagnosisResult);
        }
        try {
            StructuredDiscussionResultResponse discussionResult = generateByAi(learningPlan, diagnosisResult);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 深度讨论生成成功，provider={}，sessionId={}",
                    aiProperties.getProvider(), learningPlan.getSessionId());
            return discussionResult;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 深度讨论生成失败，自动回退规则化 DiscussionProvider，sessionId={}，reason={}",
                    learningPlan.getSessionId(), exception.getMessage());
            return ruleBasedDiscussionProvider.generate(learningPlan, diagnosisResult);
        }
    }

    private StructuredDiscussionResultResponse generateByAi(StructuredLearningPlanResponse learningPlan,
                                                            StructuredDiagnosisResultResponse diagnosisResult) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(learningPlan, diagnosisResult));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        StructuredDiscussionResultResponse discussionResult = readDiscussionResult(content);
        fillDiscussionDefaults(discussionResult, learningPlan);
        fillMisconceptionTargets(discussionResult, diagnosisResult);
        validateDiscussionResult(discussionResult, learningPlan);
        fillCreatedAt(discussionResult);
        return discussionResult;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础深度讨论 Agent 编排器。
                当前只服务单学生、单学习会话，目标知识点优先围绕牛顿第二定律。
                你必须只输出 JSON，不要输出 Markdown，不要输出多余解释。
                必须生成最多 2 轮结构化讨论，不能生成自由聊天文本。
                必须包含引导师 MODERATOR、正方 PRO、反方 CON、综合 SYNTHESIS 的结构化消息。
                输出 JSON 顶层字段必须包含：
                sessionId, targetKnowledgePointId, skipped, skipReason, discussionFocus,
                messages, synthesisConclusion, nextAction。
                messages 中每条消息必须包含：
                sessionId, targetKnowledgePointId, discussionFocus, roundNo, speakerAgent,
                messageType, argumentTitle, argumentContent, evidence, misconceptionTarget,
                studentIntervention, synthesisConclusion, nextAction。
                roundNo 只能为 1 或 2。
                speakerAgent 只能使用 MODERATOR、PRO、CON、SYNTHESIS。
                综合结论必须能作为后续 resource_bundle 的 discussionSummary 输入。
                """;
    }

    private String buildUserPrompt(StructuredLearningPlanResponse learningPlan,
                                   StructuredDiagnosisResultResponse diagnosisResult) {
        return """
                当前学科：高中物理
                当前模块：力学基础
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                讨论轮次要求：最多 2 轮
                角色要求：引导师、正方、反方、综合
                
                诊断结果 JSON：
                %s
                
                学习规划 JSON：
                %s
                
                discussionFocus：
                %s
                
                输出要求：
                1. 只输出 JSON。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. 必须保留 sessionId=%s。
                5. 必须保留 targetKnowledgePointId=%s。
                6. 反方质疑必须关联 diagnosis_report.misconceptionTags。
                7. 综合结论必须面向后续资源生成。
                """.formatted(
                writeObject(diagnosisResult),
                writeObject(learningPlan),
                learningPlan.getDiscussionFocus(),
                learningPlan.getSessionId(),
                learningPlan.getTargetKnowledgePointId()
        );
    }

    private StructuredDiscussionResultResponse readDiscussionResult(String content) {
        String jsonContent = AiJsonContentExtractor.extractObject(content, "AI 深度讨论不是纯 JSON");
        try {
            JsonNode rootNode = objectMapper.readTree(jsonContent);
            JsonNode discussionNode = unwrapDiscussionNode(rootNode);
            normalizeDiscussionNode(discussionNode);
            return objectMapper.treeToValue(discussionNode, StructuredDiscussionResultResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 深度讨论 JSON 解析失败：" + exception.getOriginalMessage(), exception);
        }
    }

    private JsonNode unwrapDiscussionNode(JsonNode rootNode) {
        if (rootNode != null && rootNode.has("discussionResult") && rootNode.get("discussionResult").isObject()) {
            return rootNode.get("discussionResult");
        }
        if (rootNode != null && rootNode.has("discussion") && rootNode.get("discussion").isObject()) {
            return rootNode.get("discussion");
        }
        if (rootNode != null && rootNode.has("result") && rootNode.get("result").isObject()) {
            return rootNode.get("result");
        }
        if (rootNode != null && rootNode.has("data") && rootNode.get("data").isObject()) {
            return rootNode.get("data");
        }
        return rootNode;
    }

    private void normalizeDiscussionNode(JsonNode discussionNode) {
        if (!(discussionNode instanceof ObjectNode objectNode)) {
            return;
        }
        normalizeTextArray(objectNode, "discussionFocus");
        normalizeTextFieldAlias(objectNode, "synthesisConclusion", "summary");
        normalizeTextFieldAlias(objectNode, "synthesisConclusion", "conclusion");
        normalizeTextFieldAlias(objectNode, "nextAction", "next");
        normalizeMessagesAlias(objectNode);
        normalizeMessages(objectNode);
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

    private void normalizeMessagesAlias(ObjectNode objectNode) {
        if (objectNode.has("messages")) {
            return;
        }
        if (objectNode.has("turns") && objectNode.get("turns").isArray()) {
            objectNode.set("messages", objectNode.get("turns"));
        } else if (objectNode.has("discussionTurns") && objectNode.get("discussionTurns").isArray()) {
            objectNode.set("messages", objectNode.get("discussionTurns"));
        } else if (objectNode.has("discussionMessages") && objectNode.get("discussionMessages").isArray()) {
            objectNode.set("messages", objectNode.get("discussionMessages"));
        } else if (objectNode.has("messageList") && objectNode.get("messageList").isArray()) {
            objectNode.set("messages", objectNode.get("messageList"));
        }
    }

    private void normalizeMessages(ObjectNode objectNode) {
        JsonNode messagesNode = objectNode.get("messages");
        if (messagesNode == null || !messagesNode.isArray()) {
            return;
        }
        for (JsonNode messageNode : messagesNode) {
            if (messageNode instanceof ObjectNode messageObjectNode) {
                normalizeMessageNode(messageObjectNode);
            }
        }
        trimMessages(objectNode, (ArrayNode) messagesNode);
    }

    private void normalizeMessageNode(ObjectNode messageObjectNode) {
        normalizeTextFieldAlias(messageObjectNode, "speakerAgent", "speaker");
        normalizeTextFieldAlias(messageObjectNode, "speakerAgent", "role");
        normalizeTextFieldAlias(messageObjectNode, "speakerAgent", "agent");
        normalizeTextFieldAlias(messageObjectNode, "speakerAgent", "speakerRole");
        normalizeTextFieldAlias(messageObjectNode, "messageType", "type");
        normalizeTextFieldAlias(messageObjectNode, "argumentTitle", "title");
        normalizeTextFieldAlias(messageObjectNode, "argumentContent", "content");
        normalizeTextFieldAlias(messageObjectNode, "argumentContent", "message");
        normalizeTextFieldAlias(messageObjectNode, "argumentContent", "text");
        normalizeTextFieldAlias(messageObjectNode, "argumentContent", "argument");
        normalizeTextFieldAlias(messageObjectNode, "evidence", "basis");
        normalizeTextFieldAlias(messageObjectNode, "evidence", "reason");
        normalizeTextFieldAlias(messageObjectNode, "evidence", "support");
        normalizeTextFieldAlias(messageObjectNode, "misconceptionTarget", "misconceptionTag");
        normalizeTextFieldAlias(messageObjectNode, "misconceptionTarget", "misconception");
        normalizeTextFieldAlias(messageObjectNode, "misconceptionTarget", "targetMisconception");
        normalizeTextFieldAlias(messageObjectNode, "studentIntervention", "studentPrompt");
        normalizeTextFieldAlias(messageObjectNode, "studentIntervention", "studentQuestion");
        normalizeTextFieldAlias(messageObjectNode, "studentIntervention", "intervention");
        normalizeTextFieldAlias(messageObjectNode, "synthesisConclusion", "summary");
        normalizeTextFieldAlias(messageObjectNode, "synthesisConclusion", "conclusion");
        normalizeTextFieldAlias(messageObjectNode, "nextAction", "next");
        normalizeSpeakerAgent(messageObjectNode);
        normalizeMessageType(messageObjectNode);
        normalizeRoundNo(messageObjectNode);
        normalizeMessageTextFieldValues(messageObjectNode);
        fillMessageDefaults(messageObjectNode);
    }

    private void trimMessages(ObjectNode discussionObjectNode,
                              ArrayNode messagesNode) {
        if (messagesNode.size() <= 6) {
            return;
        }
        ArrayNode trimmedMessages = objectMapper.createArrayNode();
        addFirstMessageBySpeaker(trimmedMessages, messagesNode, LearningAgentTypeEnum.MODERATOR.name());
        addFirstMessageBySpeaker(trimmedMessages, messagesNode, LearningAgentTypeEnum.PRO.name());
        addFirstMessageBySpeaker(trimmedMessages, messagesNode, LearningAgentTypeEnum.CON.name());
        addLastMessageBySpeaker(trimmedMessages, messagesNode, LearningAgentTypeEnum.SYNTHESIS.name());
        for (JsonNode messageNode : messagesNode) {
            if (trimmedMessages.size() >= 6) {
                break;
            }
            if (!containsSameMessage(trimmedMessages, messageNode)) {
                trimmedMessages.add(messageNode);
            }
        }
        discussionObjectNode.set("messages", trimmedMessages);
    }

    private void addFirstMessageBySpeaker(ArrayNode targetMessages,
                                          ArrayNode sourceMessages,
                                          String speakerAgent) {
        for (JsonNode messageNode : sourceMessages) {
            if (speakerAgent.equals(readSpeakerAgent(messageNode))) {
                targetMessages.add(messageNode);
                return;
            }
        }
    }

    private void addLastMessageBySpeaker(ArrayNode targetMessages,
                                         ArrayNode sourceMessages,
                                         String speakerAgent) {
        JsonNode matchedMessage = null;
        for (JsonNode messageNode : sourceMessages) {
            if (speakerAgent.equals(readSpeakerAgent(messageNode))) {
                matchedMessage = messageNode;
            }
        }
        if (matchedMessage != null) {
            targetMessages.add(matchedMessage);
        }
    }

    private boolean containsSameMessage(ArrayNode messages,
                                        JsonNode candidateMessage) {
        for (JsonNode messageNode : messages) {
            if (messageNode == candidateMessage || messageNode.equals(candidateMessage)) {
                return true;
            }
        }
        return false;
    }

    private String readSpeakerAgent(JsonNode messageNode) {
        JsonNode speakerAgentNode = messageNode.get("speakerAgent");
        return speakerAgentNode == null ? "" : speakerAgentNode.asText();
    }

    private void normalizeTextFieldAlias(ObjectNode objectNode,
                                         String targetField,
                                         String sourceField) {
        if (!objectNode.has(targetField) && objectNode.has(sourceField)) {
            objectNode.set(targetField, objectNode.get(sourceField));
        }
    }

    private void normalizeSpeakerAgent(ObjectNode messageObjectNode) {
        JsonNode speakerAgentNode = messageObjectNode.get("speakerAgent");
        if (speakerAgentNode == null || !speakerAgentNode.isTextual()) {
            return;
        }
        String normalizedSpeakerAgent = normalizeSpeakerAgentValue(speakerAgentNode.asText());
        messageObjectNode.put("speakerAgent", normalizedSpeakerAgent);
    }

    private String normalizeSpeakerAgentValue(String speakerAgent) {
        if (speakerAgent == null) {
            return "";
        }
        String trimmedSpeakerAgent = speakerAgent.trim();
        String normalizedValue = trimmedSpeakerAgent.toUpperCase();
        if ("引导师".equals(trimmedSpeakerAgent)
                || "主持人".equals(trimmedSpeakerAgent)
                || "导师".equals(trimmedSpeakerAgent)
                || "MODERATOR_AGENT".equals(normalizedValue)
                || "GUIDE".equals(normalizedValue)
                || "FACILITATOR".equals(normalizedValue)) {
            return LearningAgentTypeEnum.MODERATOR.name();
        }
        if ("正方".equals(trimmedSpeakerAgent)
                || "支持方".equals(trimmedSpeakerAgent)
                || "PRO_AGENT".equals(normalizedValue)
                || "SUPPORTER".equals(normalizedValue)) {
            return LearningAgentTypeEnum.PRO.name();
        }
        if ("反方".equals(trimmedSpeakerAgent)
                || "质疑方".equals(trimmedSpeakerAgent)
                || "挑战方".equals(trimmedSpeakerAgent)
                || "CON_AGENT".equals(normalizedValue)
                || "CHALLENGER".equals(normalizedValue)
                || "CRITIC".equals(normalizedValue)) {
            return LearningAgentTypeEnum.CON.name();
        }
        if ("综合".equals(trimmedSpeakerAgent)
                || "总结".equals(trimmedSpeakerAgent)
                || "综合者".equals(trimmedSpeakerAgent)
                || "SYNTHESIS_AGENT".equals(normalizedValue)
                || "SUMMARIZER".equals(normalizedValue)) {
            return LearningAgentTypeEnum.SYNTHESIS.name();
        }
        return normalizedValue;
    }

    private void normalizeRoundNo(ObjectNode messageObjectNode) {
        JsonNode roundNoNode = messageObjectNode.get("roundNo");
        if (roundNoNode == null || !roundNoNode.canConvertToInt()) {
            return;
        }
        int normalizedRoundNo = Math.max(1, Math.min(MAX_DISCUSSION_ROUND, roundNoNode.asInt()));
        messageObjectNode.put("roundNo", normalizedRoundNo);
    }

    private void normalizeMessageType(ObjectNode messageObjectNode) {
        JsonNode messageTypeNode = messageObjectNode.get("messageType");
        if (messageTypeNode == null || !messageTypeNode.isTextual()) {
            return;
        }
        messageObjectNode.put("messageType", normalizeMessageTypeValue(messageTypeNode.asText(), messageObjectNode));
    }

    private String normalizeMessageTypeValue(String messageType,
                                             ObjectNode messageObjectNode) {
        if (messageType == null || messageType.isBlank()) {
            return defaultMessageType(messageObjectNode);
        }
        String normalizedValue = messageType.trim().toUpperCase();
        if (isAllowedMessageType(normalizedValue)) {
            return normalizedValue;
        }
        if ("OPENING".equals(normalizedValue)
                || "INTRODUCTION".equals(normalizedValue)
                || "GUIDANCE".equals(normalizedValue)
                || "DISCUSSION_OPENING".equals(normalizedValue)
                || "开场".equals(messageType.trim())
                || "引导".equals(messageType.trim())) {
            return AgentMessageTypeEnum.DISCUSSION_BRIEF.name();
        }
        if ("PRO_ARGUMENT".equals(normalizedValue)
                || "SUPPORT_ARGUMENT".equals(normalizedValue)
                || "正方论证".equals(messageType.trim())
                || "正方".equals(messageType.trim())) {
            return AgentMessageTypeEnum.THESIS_ARGUMENT.name();
        }
        if ("CON_ARGUMENT".equals(normalizedValue)
                || "CHALLENGE".equals(normalizedValue)
                || "QUESTIONING".equals(normalizedValue)
                || "反方论证".equals(messageType.trim())
                || "反方质疑".equals(messageType.trim())) {
            return AgentMessageTypeEnum.COUNTER_ARGUMENT.name();
        }
        if ("SUMMARY".equals(normalizedValue)
                || "CONCLUSION".equals(normalizedValue)
                || "SYNTHESIS".equals(normalizedValue)
                || "综合结论".equals(messageType.trim())
                || "总结".equals(messageType.trim())) {
            return AgentMessageTypeEnum.SYNTHESIS_ARGUMENT.name();
        }
        return defaultMessageType(messageObjectNode);
    }

    private boolean isAllowedMessageType(String messageType) {
        for (AgentMessageTypeEnum messageTypeEnum : AgentMessageTypeEnum.values()) {
            if (messageTypeEnum.name().equals(messageType)) {
                return true;
            }
        }
        return false;
    }

    private void fillMessageDefaults(ObjectNode messageObjectNode) {
        putDefaultText(messageObjectNode, "messageType", defaultMessageType(messageObjectNode));
        putDefaultText(messageObjectNode, "evidence", "依据诊断误区、学习规划 discussionFocus 与牛顿第二定律 F=ma。");
        putDefaultText(messageObjectNode, "studentIntervention", "请学生先判断合力方向，再说明加速度方向。");
        putDefaultText(messageObjectNode, "nextAction", "继续推进结构化讨论");
    }

    private void normalizeMessageTextFieldValues(ObjectNode messageObjectNode) {
        normalizeTextFieldValue(messageObjectNode, "discussionFocus");
        normalizeTextFieldValue(messageObjectNode, "speakerAgent");
        normalizeTextFieldValue(messageObjectNode, "messageType");
        normalizeTextFieldValue(messageObjectNode, "argumentTitle");
        normalizeTextFieldValue(messageObjectNode, "argumentContent");
        normalizeTextFieldValue(messageObjectNode, "evidence");
        normalizeTextFieldValue(messageObjectNode, "misconceptionTarget");
        normalizeTextFieldValue(messageObjectNode, "studentIntervention");
        normalizeTextFieldValue(messageObjectNode, "synthesisConclusion");
        normalizeTextFieldValue(messageObjectNode, "nextAction");
    }

    private void normalizeTextFieldValue(ObjectNode objectNode,
                                         String fieldName) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode == null || fieldNode.isTextual() || fieldNode.isNull()) {
            return;
        }
        if (fieldNode.isArray()) {
            objectNode.put(fieldName, joinArrayText((ArrayNode) fieldNode));
        } else {
            objectNode.put(fieldName, fieldNode.toString());
        }
    }

    private String joinArrayText(ArrayNode arrayNode) {
        StringBuilder textBuilder = new StringBuilder();
        for (JsonNode itemNode : arrayNode) {
            if (textBuilder.length() > 0) {
                textBuilder.append("；");
            }
            textBuilder.append(itemNode.isTextual() ? itemNode.asText() : itemNode.toString());
        }
        return textBuilder.toString();
    }

    private String defaultMessageType(ObjectNode messageObjectNode) {
        return defaultMessageType(readSpeakerAgent(messageObjectNode));
    }

    private String defaultMessageType(String speakerAgent) {
        if (LearningAgentTypeEnum.MODERATOR.name().equals(speakerAgent)) {
            return "DISCUSSION_BRIEF";
        }
        if (LearningAgentTypeEnum.CON.name().equals(speakerAgent)) {
            return "COUNTER_ARGUMENT";
        }
        if (LearningAgentTypeEnum.SYNTHESIS.name().equals(speakerAgent)) {
            return "SYNTHESIS_ARGUMENT";
        }
        return "THESIS_ARGUMENT";
    }

    private void putDefaultText(ObjectNode objectNode,
                                String fieldName,
                                String defaultValue) {
        JsonNode fieldNode = objectNode.get(fieldName);
        if (fieldNode == null || fieldNode.asText().isBlank()) {
            objectNode.put(fieldName, defaultValue);
        }
    }

    private void validateDiscussionResult(StructuredDiscussionResultResponse discussionResult,
                                          StructuredLearningPlanResponse learningPlan) {
        if (discussionResult == null) {
            throw new IllegalStateException("AI 深度讨论为空");
        }
        requireEquals(discussionResult.getSessionId(), learningPlan.getSessionId(), "sessionId");
        requireEquals(discussionResult.getTargetKnowledgePointId(), learningPlan.getTargetKnowledgePointId(), "targetKnowledgePointId");
        requireList(discussionResult.getDiscussionFocus(), "discussionFocus");
        if (discussionResult.getMessages() == null || discussionResult.getMessages().isEmpty()) {
            throw new IllegalStateException("AI 深度讨论缺少 messages");
        }
        if (discussionResult.getMessages().size() > 6) {
            throw new IllegalStateException("AI 深度讨论消息过多，超过最多 2 轮结构");
        }
        validateMessages(discussionResult.getMessages(), learningPlan);
        requireText(discussionResult.getSynthesisConclusion(), "synthesisConclusion");
        requireText(discussionResult.getNextAction(), "nextAction");
    }

    private void fillDiscussionDefaults(StructuredDiscussionResultResponse discussionResult,
                                        StructuredLearningPlanResponse learningPlan) {
        if (discussionResult == null) {
            return;
        }
        if (discussionResult.getSessionId() == null) {
            discussionResult.setSessionId(learningPlan.getSessionId());
        }
        if (discussionResult.getTargetKnowledgePointId() == null) {
            discussionResult.setTargetKnowledgePointId(learningPlan.getTargetKnowledgePointId());
        }
        if (discussionResult.getSkipped() == null) {
            discussionResult.setSkipped(false);
        }
        if ((discussionResult.getDiscussionFocus() == null || discussionResult.getDiscussionFocus().isEmpty())
                && learningPlan.getDiscussionFocus() != null) {
            discussionResult.setDiscussionFocus(learningPlan.getDiscussionFocus());
        }
        fillMessageContextDefaults(discussionResult, learningPlan);
        if (isBlank(discussionResult.getSynthesisConclusion())) {
            discussionResult.setSynthesisConclusion(resolveSynthesisConclusion(discussionResult));
        }
        if (isBlank(discussionResult.getNextAction())) {
            discussionResult.setNextAction("进入资源生成");
        }
    }

    private void fillMessageContextDefaults(StructuredDiscussionResultResponse discussionResult,
                                            StructuredLearningPlanResponse learningPlan) {
        if (discussionResult.getMessages() == null) {
            return;
        }
        String defaultDiscussionFocus = resolveDefaultDiscussionFocus(discussionResult, learningPlan);
        for (int messageIndex = 0; messageIndex < discussionResult.getMessages().size(); messageIndex++) {
            StructuredDiscussionMessageResponse message = discussionResult.getMessages().get(messageIndex);
            if (message.getSessionId() == null) {
                message.setSessionId(discussionResult.getSessionId());
            }
            if (message.getTargetKnowledgePointId() == null) {
                message.setTargetKnowledgePointId(discussionResult.getTargetKnowledgePointId());
            }
            if (isBlank(message.getDiscussionFocus())) {
                message.setDiscussionFocus(defaultDiscussionFocus);
            }
            if (message.getRoundNo() == null) {
                message.setRoundNo(messageIndex < 3 ? 1 : 2);
            }
            if (isBlank(message.getMessageType())) {
                message.setMessageType(defaultMessageType(message.getSpeakerAgent()));
            }
            if (isBlank(message.getEvidence())) {
                message.setEvidence("依据诊断误区、学习规划 discussionFocus 与牛顿第二定律 F=ma。");
            }
            if (isBlank(message.getStudentIntervention())) {
                message.setStudentIntervention("请学生先判断合力方向，再说明加速度方向。");
            }
            if (isBlank(message.getNextAction())) {
                message.setNextAction("继续推进结构化讨论");
            }
            if (isBlank(message.getSynthesisConclusion())
                    && LearningAgentTypeEnum.SYNTHESIS.name().equals(message.getSpeakerAgent())) {
                message.setSynthesisConclusion(message.getArgumentContent());
            }
        }
    }

    private String resolveDefaultDiscussionFocus(StructuredDiscussionResultResponse discussionResult,
                                                 StructuredLearningPlanResponse learningPlan) {
        if (discussionResult.getDiscussionFocus() != null && !discussionResult.getDiscussionFocus().isEmpty()) {
            return discussionResult.getDiscussionFocus().get(0);
        }
        if (learningPlan.getDiscussionFocus() != null && !learningPlan.getDiscussionFocus().isEmpty()) {
            return learningPlan.getDiscussionFocus().get(0);
        }
        return "围绕牛顿第二定律误区进行结构化讨论";
    }

    private String resolveSynthesisConclusion(StructuredDiscussionResultResponse discussionResult) {
        if (discussionResult.getMessages() == null) {
            return "先完成受力分析，再根据合力方向和牛顿第二定律判断加速度。";
        }
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            if (LearningAgentTypeEnum.SYNTHESIS.name().equals(message.getSpeakerAgent())
                    && !isBlank(message.getSynthesisConclusion())) {
                return message.getSynthesisConclusion();
            }
        }
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            if (LearningAgentTypeEnum.SYNTHESIS.name().equals(message.getSpeakerAgent())
                    && !isBlank(message.getArgumentContent())) {
                return message.getArgumentContent();
            }
        }
        return "先完成受力分析，再根据合力方向和牛顿第二定律判断加速度。";
    }

    private void fillMisconceptionTargets(StructuredDiscussionResultResponse discussionResult,
                                          StructuredDiagnosisResultResponse diagnosisResult) {
        if (discussionResult == null || discussionResult.getMessages() == null) {
            return;
        }
        String defaultMisconceptionTarget = resolveDefaultMisconceptionTarget(diagnosisResult);
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            if (message.getMisconceptionTarget() == null || message.getMisconceptionTarget().isBlank()) {
                message.setMisconceptionTarget(defaultMisconceptionTarget);
            }
        }
    }

    private String resolveDefaultMisconceptionTarget(StructuredDiagnosisResultResponse diagnosisResult) {
        if (diagnosisResult != null
                && diagnosisResult.getMisconceptionTags() != null
                && !diagnosisResult.getMisconceptionTags().isEmpty()) {
            return diagnosisResult.getMisconceptionTags().get(0);
        }
        return "GENERAL_MISCONCEPTION";
    }

    private void validateMessages(List<StructuredDiscussionMessageResponse> messages,
                                  StructuredLearningPlanResponse learningPlan) {
        Set<String> speakerAgents = new HashSet<>();
        for (StructuredDiscussionMessageResponse message : messages) {
            requireEquals(message.getSessionId(), learningPlan.getSessionId(), "message.sessionId");
            requireEquals(message.getTargetKnowledgePointId(), learningPlan.getTargetKnowledgePointId(), "message.targetKnowledgePointId");
            requireText(message.getDiscussionFocus(), "message.discussionFocus");
            if (message.getRoundNo() == null || message.getRoundNo() < 1 || message.getRoundNo() > MAX_DISCUSSION_ROUND) {
                throw new IllegalStateException("AI 深度讨论 roundNo 超过最多 2 轮");
            }
            requireText(message.getSpeakerAgent(), "message.speakerAgent");
            requireAllowedSpeakerAgent(message.getSpeakerAgent());
            speakerAgents.add(message.getSpeakerAgent());
            requireText(message.getMessageType(), "message.messageType");
            requireText(message.getArgumentTitle(), "message.argumentTitle");
            requireText(message.getArgumentContent(), "message.argumentContent");
            requireText(message.getEvidence(), "message.evidence");
            requireText(message.getMisconceptionTarget(), "message.misconceptionTarget");
            requireText(message.getStudentIntervention(), "message.studentIntervention");
            requireText(message.getNextAction(), "message.nextAction");
            if (LearningAgentTypeEnum.SYNTHESIS.name().equals(message.getSpeakerAgent())) {
                requireText(message.getSynthesisConclusion(), "message.synthesisConclusion");
            }
        }
        requireSpeaker(speakerAgents, LearningAgentTypeEnum.MODERATOR.name());
        requireSpeaker(speakerAgents, LearningAgentTypeEnum.PRO.name());
        requireSpeaker(speakerAgents, LearningAgentTypeEnum.CON.name());
        requireSpeaker(speakerAgents, LearningAgentTypeEnum.SYNTHESIS.name());
    }

    private void requireSpeaker(Set<String> speakerAgents,
                                String speakerAgent) {
        if (!speakerAgents.contains(speakerAgent)) {
            throw new IllegalStateException("AI 深度讨论缺少角色 " + speakerAgent);
        }
    }

    private void requireAllowedSpeakerAgent(String speakerAgent) {
        List<String> allowedSpeakerAgents = List.of(
                LearningAgentTypeEnum.MODERATOR.name(),
                LearningAgentTypeEnum.PRO.name(),
                LearningAgentTypeEnum.CON.name(),
                LearningAgentTypeEnum.SYNTHESIS.name()
        );
        if (!allowedSpeakerAgents.contains(speakerAgent)) {
            throw new IllegalStateException("AI 深度讨论 speakerAgent 不合法");
        }
    }

    private void fillCreatedAt(StructuredDiscussionResultResponse discussionResult) {
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            if (message.getCreatedAt() == null) {
                message.setCreatedAt(LocalDateTime.now());
            }
        }
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 深度讨论 Prompt 序列化失败", exception);
        }
    }

    private void requireEquals(Long actual,
                               Long expected,
                               String fieldName) {
        if (actual == null || !actual.equals(expected)) {
            throw new IllegalStateException("AI 深度讨论 " + fieldName + " 不匹配");
        }
    }

    private void requireText(String value,
                             String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("AI 深度讨论缺少 " + fieldName);
        }
    }

    private void requireList(List<String> values,
                             String fieldName) {
        if (values == null || values.isEmpty()) {
            throw new IllegalStateException("AI 深度讨论缺少 " + fieldName);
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
