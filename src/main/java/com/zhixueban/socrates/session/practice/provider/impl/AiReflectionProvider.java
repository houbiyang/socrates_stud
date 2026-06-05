package com.zhixueban.socrates.session.practice.provider.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.ai.util.AiJsonContentExtractor;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.provider.ReflectionProvider;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * AI 反思报告 Provider。
 *
 * <p>AI 只增强反思表达，不参与判题、不生成练习记录、不覆盖确定性掌握度计算。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiReflectionProvider implements ReflectionProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "reflection";

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiReflectionProvider.class);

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
    private final RuleBasedReflectionProvider ruleBasedReflectionProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiReflectionProvider(AiProperties aiProperties,
                                AiChatClient aiChatClient,
                                RuleBasedReflectionProvider ruleBasedReflectionProvider,
                                ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedReflectionProvider = ruleBasedReflectionProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 根据练习记录生成反思报告。
     *
     * @param diagnosisResult 诊断结果
     * @param learningPlan 学习规划
     * @param discussionResult 讨论结果
     * @param resourceBundle 资源包
     * @param exerciseItems 练习题
     * @param exerciseRecords 练习记录
     * @return 结构化反思报告
     */
    @Override
    public StructuredReflectionReportResponse generate(StructuredDiagnosisResultResponse diagnosisResult,
                                                       StructuredLearningPlanResponse learningPlan,
                                                       StructuredDiscussionResultResponse discussionResult,
                                                       StructuredResourceBundleResponse resourceBundle,
                                                       List<StructuredExerciseItemResponse> exerciseItems,
                                                       List<StructuredExerciseRecordResponse> exerciseRecords) {
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        StructuredReflectionReportResponse deterministicReport = ruleBasedReflectionProvider.generate(
                diagnosisResult, learningPlan, discussionResult, resourceBundle, exerciseItems, exerciseRecords);
        if (!aiProperties.isEnabled() || !aiProperties.isReflectionEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_REFLECTION_ENABLED=false");
            LOGGER.info("AI 反思生成未启用，使用规则化 ReflectionProvider");
            return deterministicReport;
        }
        try {
            StructuredReflectionReportResponse reflectionReport = generateByAi(
                    diagnosisResult, learningPlan, discussionResult, resourceBundle, exerciseItems, exerciseRecords, deterministicReport);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 反思生成成功，provider={}，sessionId={}", aiProperties.getProvider(), resourceBundle.getSessionId());
            return reflectionReport;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 反思生成失败，自动回退规则化 ReflectionProvider，sessionId={}，reason={}",
                    resourceBundle.getSessionId(), exception.getMessage());
            return deterministicReport;
        }
    }

    private StructuredReflectionReportResponse generateByAi(StructuredDiagnosisResultResponse diagnosisResult,
                                                            StructuredLearningPlanResponse learningPlan,
                                                            StructuredDiscussionResultResponse discussionResult,
                                                            StructuredResourceBundleResponse resourceBundle,
                                                            List<StructuredExerciseItemResponse> exerciseItems,
                                                            List<StructuredExerciseRecordResponse> exerciseRecords,
                                                            StructuredReflectionReportResponse deterministicReport) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(
                diagnosisResult, learningPlan, discussionResult, resourceBundle, exerciseItems, exerciseRecords, deterministicReport));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        LOGGER.info("AI 反思生成原始响应摘要，sessionId={}，responseLength={}",
                resourceBundle.getSessionId(), content == null ? 0 : content.length());
        StructuredReflectionReportResponse reflectionReport = readReflectionReport(content);
        validateReflectionReport(reflectionReport, deterministicReport);
        applyDeterministicFacts(reflectionReport, deterministicReport);
        LOGGER.info("AI 反思 JSON 解析与字段校验通过，sessionId={}，masteryAfter={}，accuracy={}",
                reflectionReport.getSessionId(), reflectionReport.getMasteryAfter(), reflectionReport.getExerciseAccuracy());
        return reflectionReport;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础反思报告 Agent。
                AI 只能生成反思文本、反思问题和下一步建议。
                AI 不能判题，不能生成 exercise_record，不能改写学生作答结果，不能随意覆盖 masteryAfter。
                判题结果、正确率、误区命中和掌握度变化必须以输入中的确定性结果为准。
                你必须只输出 JSON，不要输出 Markdown，不要输出多余解释。
                输出 JSON 字段必须包含：
                sessionId, targetKnowledgePointId, masteryBefore, masteryAfter,
                correctedMisconceptions, remainingMisconceptions, learningSummary,
                reflectionQuestions, nextStepSuggestion, exerciseAccuracy, createdAt。
                """;
    }

    private String buildUserPrompt(StructuredDiagnosisResultResponse diagnosisResult,
                                   StructuredLearningPlanResponse learningPlan,
                                   StructuredDiscussionResultResponse discussionResult,
                                   StructuredResourceBundleResponse resourceBundle,
                                   List<StructuredExerciseItemResponse> exerciseItems,
                                   List<StructuredExerciseRecordResponse> exerciseRecords,
                                   StructuredReflectionReportResponse deterministicReport) {
        return """
                当前学科：高中物理
                当前模块：力学基础
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                
                诊断结果 JSON：
                %s
                
                掌握度初始值：
                %s
                
                学习规划 JSON：
                %s
                
                深度讨论综合结论：
                %s
                
                资源包摘要 JSON：
                %s
                
                练习题 JSON：
                %s
                
                学生提交答案与判题结果 JSON：
                %s
                
                正确率：
                %s
                
                掌握度变化：
                masteryBefore=%s, masteryAfter=%s
                
                误区命中情况：
                correctedMisconceptions=%s, remainingMisconceptions=%s
                
                输出要求：
                1. 只输出 JSON。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. 必须保留 sessionId=%s。
                5. 必须保留 targetKnowledgePointId=%s。
                6. masteryBefore、masteryAfter、exerciseAccuracy 必须使用上面的确定性结果。
                7. correctedMisconceptions 与 remainingMisconceptions 必须使用上面的确定性结果。
                8. learningSummary 必须明确引用真实 exercise_record 的作答结果和误区命中。
                """.formatted(
                writeObject(diagnosisResult),
                diagnosisResult.getMastery(),
                writeObject(learningPlan),
                discussionResult == null ? "" : discussionResult.getSynthesisConclusion(),
                writeObject(resourceBundle),
                writeObject(exerciseItems),
                writeObject(exerciseRecords),
                deterministicReport.getExerciseAccuracy(),
                deterministicReport.getMasteryBefore(),
                deterministicReport.getMasteryAfter(),
                deterministicReport.getCorrectedMisconceptions(),
                deterministicReport.getRemainingMisconceptions(),
                deterministicReport.getSessionId(),
                deterministicReport.getTargetKnowledgePointId()
        );
    }

    private StructuredReflectionReportResponse readReflectionReport(String content) {
        String jsonContent = AiJsonContentExtractor.extractObject(content, "AI 反思报告不是纯 JSON");
        try {
            return objectMapper.readValue(jsonContent, StructuredReflectionReportResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 反思报告 JSON 解析失败", exception);
        }
    }

    private void validateReflectionReport(StructuredReflectionReportResponse reflectionReport,
                                          StructuredReflectionReportResponse deterministicReport) {
        if (reflectionReport == null) {
            throw new IllegalStateException("AI 反思报告为空");
        }
        requireEquals(reflectionReport.getSessionId(), deterministicReport.getSessionId(), "sessionId");
        requireEquals(reflectionReport.getTargetKnowledgePointId(), deterministicReport.getTargetKnowledgePointId(), "targetKnowledgePointId");
        requireNumber(reflectionReport.getMasteryBefore(), "masteryBefore");
        requireNumber(reflectionReport.getMasteryAfter(), "masteryAfter");
        requireNumber(reflectionReport.getExerciseAccuracy(), "exerciseAccuracy");
        requireList(reflectionReport.getCorrectedMisconceptions(), "correctedMisconceptions");
        requireList(reflectionReport.getRemainingMisconceptions(), "remainingMisconceptions");
        requireText(reflectionReport.getLearningSummary(), "learningSummary");
        requireList(reflectionReport.getReflectionQuestions(), "reflectionQuestions");
        requireText(reflectionReport.getNextStepSuggestion(), "nextStepSuggestion");
    }

    private void applyDeterministicFacts(StructuredReflectionReportResponse reflectionReport,
                                         StructuredReflectionReportResponse deterministicReport) {
        reflectionReport.setSessionId(deterministicReport.getSessionId());
        reflectionReport.setTargetKnowledgePointId(deterministicReport.getTargetKnowledgePointId());
        reflectionReport.setMasteryBefore(deterministicReport.getMasteryBefore());
        reflectionReport.setMasteryAfter(deterministicReport.getMasteryAfter());
        reflectionReport.setExerciseAccuracy(deterministicReport.getExerciseAccuracy());
        reflectionReport.setCorrectedMisconceptions(deterministicReport.getCorrectedMisconceptions());
        reflectionReport.setRemainingMisconceptions(deterministicReport.getRemainingMisconceptions());
        if (reflectionReport.getCreatedAt() == null) {
            reflectionReport.setCreatedAt(LocalDateTime.now());
        }
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 反思 Prompt 序列化失败", exception);
        }
    }

    private void requireEquals(Long actual,
                               Long expected,
                               String fieldName) {
        if (actual == null || !actual.equals(expected)) {
            throw new IllegalStateException("AI 反思报告 " + fieldName + " 不匹配");
        }
    }

    private void requireNumber(Double value,
                               String fieldName) {
        if (value == null) {
            throw new IllegalStateException("AI 反思报告缺少 " + fieldName);
        }
    }

    private void requireList(List<String> value,
                             String fieldName) {
        if (value == null) {
            throw new IllegalStateException("AI 反思报告缺少 " + fieldName);
        }
    }

    private void requireText(String value,
                             String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("AI 反思报告缺少 " + fieldName);
        }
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
