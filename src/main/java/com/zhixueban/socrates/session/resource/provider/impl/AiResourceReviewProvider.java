package com.zhixueban.socrates.session.resource.provider.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.ai.util.AiJsonContentExtractor;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceReviewProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * AI 资源审核 Provider。
 *
 * <p>只有 AI_ENABLED 与 AI_RESOURCE_REVIEW_ENABLED 同时开启时才尝试 AI；失败时回退规则化审核。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Primary
@Component
public class AiResourceReviewProvider implements ResourceReviewProvider {

    /**
     * Provider 阶段编码。
     */
    private static final String PROVIDER_STAGE = "resourceReview";

    /**
     * 最大资源审核返工次数。
     */
    private static final int MAX_RETRY_COUNT = 2;

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(AiResourceReviewProvider.class);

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
    private final RuleBasedResourceReviewProvider ruleBasedResourceReviewProvider;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    public AiResourceReviewProvider(AiProperties aiProperties,
                                    AiChatClient aiChatClient,
                                    RuleBasedResourceReviewProvider ruleBasedResourceReviewProvider,
                                    ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.aiChatClient = aiChatClient;
        this.ruleBasedResourceReviewProvider = ruleBasedResourceReviewProvider;
        this.objectMapper = objectMapper;
    }

    /**
     * 审核资源包。
     *
     * @param resourceBundle 资源包
     * @param diagnosisResult 诊断结果
     * @param discussionResult 讨论结果
     * @return 审核结果
     */
    @Override
    public ResourceReviewResultResponse review(StructuredResourceBundleResponse resourceBundle,
                                               StructuredDiagnosisResultResponse diagnosisResult,
                                               StructuredDiscussionResultResponse discussionResult) {
        AiProviderExecutionContext.startStage(PROVIDER_STAGE);
        if (!aiProperties.isEnabled() || !aiProperties.isResourceReviewEnabled()) {
            AiProviderExecutionContext.recordRuleBased(PROVIDER_STAGE, "AI_ENABLED=false 或 AI_RESOURCE_REVIEW_ENABLED=false");
            LOGGER.info("AI 资源审核未启用，使用规则化 ResourceReviewProvider");
            return ruleBasedResourceReviewProvider.review(resourceBundle, diagnosisResult, discussionResult);
        }
        try {
            ResourceReviewResultResponse reviewResult = reviewByAi(resourceBundle, diagnosisResult, discussionResult);
            AiProviderExecutionContext.recordAiSuccessIfAbsent(PROVIDER_STAGE, aiProperties.getProvider(), resolveConfiguredModel());
            LOGGER.info("AI 资源审核成功，provider={}，sessionId={}",
                    aiProperties.getProvider(), resourceBundle.getSessionId());
            return reviewResult;
        } catch (RuntimeException exception) {
            AiProviderExecutionContext.recordFallback(PROVIDER_STAGE, exception.getMessage());
            LOGGER.warn("AI 资源审核失败，自动回退规则化 ResourceReviewProvider，sessionId={}，reason={}",
                    resourceBundle.getSessionId(), exception.getMessage());
            return ruleBasedResourceReviewProvider.review(resourceBundle, diagnosisResult, discussionResult);
        }
    }

    private ResourceReviewResultResponse reviewByAi(StructuredResourceBundleResponse resourceBundle,
                                                    StructuredDiagnosisResultResponse diagnosisResult,
                                                    StructuredDiscussionResultResponse discussionResult) {
        AiChatRequest request = new AiChatRequest();
        request.setSystemPrompt(buildSystemPrompt());
        request.setUserPrompt(buildUserPrompt(resourceBundle, diagnosisResult, discussionResult));
        request.setTemperature(resolveTemperature());
        String content = aiChatClient.chat(request);
        LOGGER.info("AI 资源审核原始响应摘要，sessionId={}，responseLength={}",
                resourceBundle.getSessionId(), content == null ? 0 : content.length());
        ResourceReviewResultResponse reviewResult = readReviewResult(content);
        validateReviewResult(reviewResult, resourceBundle);
        LOGGER.info("AI 资源审核 JSON 解析与字段校验通过，sessionId={}，passed={}，issueCount={}，retryCount={}",
                resourceBundle.getSessionId(),
                reviewResult.getPassed(),
                reviewResult.getIssues() == null ? 0 : reviewResult.getIssues().size(),
                reviewResult.getRetryCount());
        if (reviewResult.getReviewedAt() == null) {
            reviewResult.setReviewedAt(LocalDateTime.now());
        }
        return reviewResult;
    }

    private String buildSystemPrompt() {
        return """
                你是高中物理力学基础资源审核 Agent。
                你必须只输出 JSON，不要输出 Markdown，不要输出多余解释。
                输出 JSON 字段必须包含：passed, issues, retryCount, reviewedAt。
                issues 必须是可执行修改建议，不要写空泛评价。
                审核失败时 issues 不能为空。
                retryCount 必须等于资源包当前 retryCount，且不能超过 2。
                """;
    }

    private String buildUserPrompt(StructuredResourceBundleResponse resourceBundle,
                                   StructuredDiagnosisResultResponse diagnosisResult,
                                   StructuredDiscussionResultResponse discussionResult) {
        return """
                当前学科：高中物理
                当前知识点：牛顿第二定律或 targetKnowledgePointId 对应知识点
                
                资源包内容 JSON：
                %s
                
                诊断误区：
                %s
                
                学习目标：
                %s
                
                讨论综合结论：
                %s
                
                审核标准：
                1. 必须有关联 sessionId。
                2. 必须有关联 targetKnowledgePointId。
                3. explanation 必须非空。
                4. misconceptionTags 非空时，misconceptionCorrection 必须非空。
                5. discussion_turn 有综合结论时，discussionSummary 必须非空。
                6. difficultyLevel 必须与 mastery 区间基本匹配。
                7. issues 必须是可执行修改建议。
                
                输出要求：
                1. 只输出 JSON。
                2. 不要输出 Markdown。
                3. 不要输出多余解释。
                4. retryCount 必须为 %s。
                """.formatted(
                writeObject(resourceBundle),
                diagnosisResult.getMisconceptionTags(),
                diagnosisResult.getSummary(),
                discussionResult == null ? "" : discussionResult.getSynthesisConclusion(),
                resourceBundle.getRetryCount() == null ? 0 : resourceBundle.getRetryCount()
        );
    }

    private ResourceReviewResultResponse readReviewResult(String content) {
        String jsonContent = AiJsonContentExtractor.extractObject(content, "AI 资源审核结果不是纯 JSON");
        try {
            return objectMapper.readValue(jsonContent, ResourceReviewResultResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 资源审核 JSON 解析失败", exception);
        }
    }

    private void validateReviewResult(ResourceReviewResultResponse reviewResult,
                                      StructuredResourceBundleResponse resourceBundle) {
        if (reviewResult == null) {
            throw new IllegalStateException("AI 资源审核结果为空");
        }
        if (reviewResult.getPassed() == null) {
            throw new IllegalStateException("AI 资源审核缺少 passed");
        }
        if (reviewResult.getIssues() == null) {
            throw new IllegalStateException("AI 资源审核缺少 issues");
        }
        if (!Boolean.TRUE.equals(reviewResult.getPassed()) && reviewResult.getIssues().isEmpty()) {
            throw new IllegalStateException("AI 资源审核失败时 issues 不能为空");
        }
        int expectedRetryCount = resourceBundle.getRetryCount() == null ? 0 : resourceBundle.getRetryCount();
        if (reviewResult.getRetryCount() == null
                || reviewResult.getRetryCount() < 0
                || reviewResult.getRetryCount() > MAX_RETRY_COUNT
                || reviewResult.getRetryCount() != expectedRetryCount) {
            throw new IllegalStateException("AI 资源审核 retryCount 无效");
        }
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 资源审核 Prompt 序列化失败", exception);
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
