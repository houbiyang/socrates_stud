package com.zhixueban.socrates.ai;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * AI Provider 单次请求执行上下文。
 *
 * <p>用于在 Provider 与流程服务之间传递灰度观测摘要，不参与业务决策。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public final class AiProviderExecutionContext {

    /**
     * 当前阶段。
     */
    private static final ThreadLocal<String> CURRENT_STAGE = new ThreadLocal<>();

    /**
     * 当前请求内的 Provider 使用情况。
     */
    private static final ThreadLocal<Map<String, ProviderUsage>> USAGE_MAP =
            ThreadLocal.withInitial(LinkedHashMap::new);

    private AiProviderExecutionContext() {
    }

    /**
     * 开始记录某个阶段。
     *
     * @param stage 阶段编码
     */
    public static void startStage(String stage) {
        CURRENT_STAGE.set(stage);
        USAGE_MAP.get().remove(stage);
    }

    /**
     * 记录规则 Provider 使用情况。
     *
     * @param stage 阶段编码
     * @param reason 原因
     */
    public static void recordRuleBased(String stage,
                                       String reason) {
        USAGE_MAP.get().put(stage, new ProviderUsage(stage, "RULE_BASED", null, null, false, normalize(reason)));
    }

    /**
     * 记录当前阶段 AI Provider 调用成功。
     *
     * @param providerCode 供应商编码
     * @param model 模型 ID
     */
    public static void recordAiSuccess(String providerCode,
                                       String model) {
        String stage = CURRENT_STAGE.get();
        if (stage == null || stage.isBlank()) {
            return;
        }
        USAGE_MAP.get().put(stage, new ProviderUsage(stage, "AI", providerCode, model, false, null));
    }

    /**
     * 当前阶段没有 AI 成功记录时，补充配置层面的 AI Provider 使用情况。
     *
     * @param stage 阶段编码
     * @param providerCode 供应商编码
     * @param model 模型 ID
     */
    public static void recordAiSuccessIfAbsent(String stage,
                                               String providerCode,
                                               String model) {
        ProviderUsage existingUsage = USAGE_MAP.get().get(stage);
        if (existingUsage != null && "AI".equals(existingUsage.mode())) {
            return;
        }
        USAGE_MAP.get().put(stage, new ProviderUsage(stage, "AI", providerCode, model, false, null));
    }

    /**
     * 记录当前阶段发生 fallback。
     *
     * @param stage 阶段编码
     * @param reason fallback 原因
     */
    public static void recordFallback(String stage,
                                      String reason) {
        USAGE_MAP.get().put(stage, new ProviderUsage(stage, "RULE_BASED", null, null, true, normalize(reason)));
    }

    /**
     * 追加 Provider 摘要到 Redis 状态 Map。
     *
     * @param stateValueMap Redis 状态 Map
     */
    public static void appendSummary(Map<String, String> stateValueMap) {
        Map<String, ProviderUsage> usageMap = USAGE_MAP.get();
        Set<String> fallbackStages = new LinkedHashSet<>();
        String existingFallbackStages = stateValueMap.get("fallbackStages");
        if (existingFallbackStages != null && !existingFallbackStages.isBlank()) {
            for (String stage : existingFallbackStages.split(",")) {
                if (!stage.isBlank()) {
                    fallbackStages.add(stage);
                }
            }
        }
        String lastErrorSummary = null;
        for (ProviderUsage usage : usageMap.values()) {
            String keyPrefix = usage.stage() + "Provider";
            stateValueMap.put(keyPrefix, usage.label());
            stateValueMap.put(keyPrefix + "Fallback", String.valueOf(usage.fallback()));
            if (usage.fallback()) {
                fallbackStages.add(usage.stage());
                lastErrorSummary = usage.errorSummary();
                stateValueMap.put(keyPrefix + "FallbackReason", usage.errorSummary());
            }
        }
        if (!fallbackStages.isEmpty()) {
            stateValueMap.put("fallbackStages", String.join(",", fallbackStages));
        }
        if (lastErrorSummary != null && !lastErrorSummary.isBlank()) {
            stateValueMap.put("lastAiErrorSummary", lastErrorSummary);
        }
        usageMap.clear();
        CURRENT_STAGE.remove();
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }
        String normalizedValue = value.replace('\n', ' ').replace('\r', ' ').trim();
        return normalizedValue.length() <= 180 ? normalizedValue : normalizedValue.substring(0, 180);
    }

    /**
     * Provider 使用情况。
     *
     * @param stage 阶段编码
     * @param mode 使用模式
     * @param providerCode 供应商编码
     * @param model 模型 ID
     * @param fallback 是否发生 fallback
     * @param errorSummary 错误摘要
     */
    private record ProviderUsage(String stage,
                                 String mode,
                                 String providerCode,
                                 String model,
                                 boolean fallback,
                                 String errorSummary) {

        private String label() {
            if (!"AI".equals(mode)) {
                return "RULE_BASED";
            }
            if (model == null || model.isBlank()) {
                return "AI:" + providerCode;
            }
            return "AI:" + providerCode + "/" + model;
        }
    }
}
