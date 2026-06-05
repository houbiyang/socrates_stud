package com.zhixueban.socrates.ai.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiChatClient;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.ai.model.AiChatRequest;
import com.zhixueban.socrates.ai.model.OpenAiChatCompletionRequest;
import com.zhixueban.socrates.ai.model.OpenAiChatCompletionResponse;
import com.zhixueban.socrates.ai.model.OpenAiChatMessage;
import com.zhixueban.socrates.config.AiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * OpenAI-compatible AI 对话客户端。
 *
 * <p>当前支持 DeepSeek 与 Kimi，调用失败时由上层业务 Provider 回退规则化实现。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class OpenAiCompatibleAiChatClient implements AiChatClient {

    /**
     * 日志。
     */
    private static final Logger LOGGER = LoggerFactory.getLogger(OpenAiCompatibleAiChatClient.class);

    /**
     * Chat Completions 路径。
     */
    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";

    /**
     * AI 配置。
     */
    private final AiProperties aiProperties;

    /**
     * JSON 工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * HTTP 客户端。
     */
    private final HttpClient httpClient;

    public OpenAiCompatibleAiChatClient(AiProperties aiProperties,
                                        ObjectMapper objectMapper) {
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(resolveTimeoutSeconds()))
                .build();
    }

    /**
     * 执行对话补全。
     *
     * @param request 对话请求
     * @return 模型输出文本
     */
    @Override
    public String chat(AiChatRequest request) {
        List<ProviderCandidate> candidates = resolveProviderCandidates();
        if (candidates.isEmpty()) {
            throw new IllegalStateException("AI Provider 未配置可用 API Key");
        }
        RuntimeException lastException = null;
        for (ProviderCandidate candidate : candidates) {
            try {
                return callProvider(candidate, request);
            } catch (RuntimeException exception) {
                lastException = exception;
                LOGGER.warn("AI Provider 调用失败，provider={}，reason={}", candidate.providerCode(), exception.getMessage());
            }
        }
        throw new IllegalStateException("所有 AI Provider 调用失败", lastException);
    }

    private String callProvider(ProviderCandidate candidate,
                                AiChatRequest request) {
        int maxAttempts = Math.max(1, resolveMaxRetries() + 1);
        RuntimeException lastException = null;
        for (int attemptIndex = 1; attemptIndex <= maxAttempts; attemptIndex++) {
            long startNanoTime = System.nanoTime();
            try {
                String responseBody = send(candidate, request);
                String content = readContent(responseBody);
                if (isBlank(content)) {
                    throw new IllegalStateException("AI 返回内容为空");
                }
                long elapsedMillis = (System.nanoTime() - startNanoTime) / 1_000_000;
                AiProviderExecutionContext.recordAiSuccess(candidate.providerCode(), candidate.model());
                LOGGER.info("AI Provider 调用成功，provider={}，model={}，attempt={}，elapsedMillis={}",
                        candidate.providerCode(), candidate.model(), attemptIndex, elapsedMillis);
                return content;
            } catch (RuntimeException exception) {
                lastException = exception;
                long elapsedMillis = (System.nanoTime() - startNanoTime) / 1_000_000;
                LOGGER.warn("AI Provider 单次调用失败，provider={}，model={}，attempt={}，elapsedMillis={}，reason={}",
                        candidate.providerCode(), candidate.model(), attemptIndex, elapsedMillis, exception.getMessage());
            }
        }
        throw new IllegalStateException("AI Provider 调用重试后仍失败，provider=" + candidate.providerCode(), lastException);
    }

    private String send(ProviderCandidate candidate,
                        AiChatRequest request) {
        try {
            LOGGER.info("AI Provider 调用开始，provider={}，model={}，baseUrl={}",
                    candidate.providerCode(), candidate.model(), candidate.baseUrl());
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(resolveChatCompletionsUrl(candidate.baseUrl())))
                    .timeout(Duration.ofSeconds(resolveTimeoutSeconds()))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + candidate.apiKey())
                    .POST(HttpRequest.BodyPublishers.ofString(writeRequestBody(candidate, request)))
                    .build();
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException("AI HTTP 状态码异常：" + response.statusCode());
            }
            LOGGER.info("AI Provider 响应已接收，provider={}，model={}，responseLength={}",
                    candidate.providerCode(), candidate.model(), response.body() == null ? 0 : response.body().length());
            return response.body();
        } catch (IOException exception) {
            throw new IllegalStateException("AI HTTP 调用失败", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("AI HTTP 调用被中断", exception);
        }
    }

    private String writeRequestBody(ProviderCandidate candidate,
                                    AiChatRequest request) {
        OpenAiChatCompletionRequest completionRequest = new OpenAiChatCompletionRequest();
        completionRequest.setModel(candidate.model());
        completionRequest.setTemperature(request.getTemperature());
        completionRequest.setMessages(List.of(
                new OpenAiChatMessage("system", request.getSystemPrompt()),
                new OpenAiChatMessage("user", request.getUserPrompt())
        ));
        try {
            return objectMapper.writeValueAsString(completionRequest);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 请求序列化失败", exception);
        }
    }

    private String readContent(String responseBody) {
        try {
            OpenAiChatCompletionResponse response = objectMapper.readValue(responseBody, OpenAiChatCompletionResponse.class);
            if (response.getChoices() == null || response.getChoices().isEmpty()) {
                return "";
            }
            OpenAiChatCompletionResponse.Choice choice = response.getChoices().get(0);
            if (choice.getMessage() == null) {
                return "";
            }
            return choice.getMessage().getContent();
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("AI 响应解析失败", exception);
        }
    }

    private List<ProviderCandidate> resolveProviderCandidates() {
        List<ProviderCandidate> candidates = new ArrayList<>();
        addProviderCandidate(candidates, normalizeProvider(aiProperties.getProvider()));
        if (aiProperties.isFallbackEnabled()) {
            String fallbackProvider = "kimi".equals(normalizeProvider(aiProperties.getProvider())) ? "deepseek" : "kimi";
            addProviderCandidate(candidates, fallbackProvider);
        }
        return candidates;
    }

    private void addProviderCandidate(List<ProviderCandidate> candidates,
                                      String providerCode) {
        AiProperties.ProviderProperties providerProperties = resolveProviderProperties(providerCode);
        if (providerProperties == null || isBlank(providerProperties.getApiKey())) {
            LOGGER.info("AI Provider 缺少 API Key，跳过 provider={}", providerCode);
            return;
        }
        if (isBlank(providerProperties.getBaseUrl()) || isBlank(providerProperties.getModel())) {
            LOGGER.info("AI Provider 配置不完整，跳过 provider={}", providerCode);
            return;
        }
        candidates.add(new ProviderCandidate(
                providerCode,
                providerProperties.getBaseUrl(),
                providerProperties.getApiKey(),
                providerProperties.getModel()
        ));
    }

    private AiProperties.ProviderProperties resolveProviderProperties(String providerCode) {
        if ("kimi".equals(providerCode)) {
            return aiProperties.getKimi();
        }
        if ("deepseek".equals(providerCode)) {
            return aiProperties.getDeepseek();
        }
        return null;
    }

    private String resolveChatCompletionsUrl(String baseUrl) {
        String normalizedBaseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (normalizedBaseUrl.endsWith(CHAT_COMPLETIONS_PATH)) {
            return normalizedBaseUrl;
        }
        return normalizedBaseUrl + CHAT_COMPLETIONS_PATH;
    }

    private int resolveTimeoutSeconds() {
        return aiProperties.getTimeoutSeconds() == null || aiProperties.getTimeoutSeconds() <= 0
                ? 10
                : aiProperties.getTimeoutSeconds();
    }

    private int resolveMaxRetries() {
        return aiProperties.getMaxRetries() == null || aiProperties.getMaxRetries() < 0
                ? 0
                : aiProperties.getMaxRetries();
    }

    private String normalizeProvider(String providerCode) {
        return isBlank(providerCode) ? "deepseek" : providerCode.trim().toLowerCase();
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * AI Provider 候选项。
     *
     * @param providerCode 供应商编码
     * @param baseUrl Base URL
     * @param apiKey API Key
     * @param model 模型 ID
     */
    private record ProviderCandidate(String providerCode, String baseUrl, String apiKey, String model) {
    }
}
