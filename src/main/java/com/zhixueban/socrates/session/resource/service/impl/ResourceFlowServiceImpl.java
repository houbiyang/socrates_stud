package com.zhixueban.socrates.session.resource.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.ResourceBundleStatusEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceProvider;
import com.zhixueban.socrates.session.resource.provider.ResourceReviewProvider;
import com.zhixueban.socrates.session.resource.service.ResourceFlowService;
import com.zhixueban.socrates.service.DiagnosisReportService;
import com.zhixueban.socrates.service.DiscussionTurnService;
import com.zhixueban.socrates.service.LearningPlanService;
import com.zhixueban.socrates.service.ResourceBundleService;
import com.zhixueban.socrates.service.StudySessionService;
import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 资源生成流程服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class ResourceFlowServiceImpl implements ResourceFlowService {

    /**
     * 最大资源审核返工次数。
     */
    private static final int MAX_RETRY_COUNT = 2;

    /**
     * 学习会话服务。
     */
    private final StudySessionService studySessionService;

    /**
     * 诊断报告服务。
     */
    private final DiagnosisReportService diagnosisReportService;

    /**
     * 学习规划服务。
     */
    private final LearningPlanService learningPlanService;

    /**
     * 讨论轮次服务。
     */
    private final DiscussionTurnService discussionTurnService;

    /**
     * 资源包服务。
     */
    private final ResourceBundleService resourceBundleService;

    /**
     * 资源生成 Provider。
     */
    private final ResourceProvider resourceProvider;

    /**
     * 资源审核 Provider。
     */
    private final ResourceReviewProvider resourceReviewProvider;

    /**
     * Redis 模板。
     */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * SSE 连接管理器。
     */
    private final SseEmitterManager sseEmitterManager;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    public ResourceFlowServiceImpl(StudySessionService studySessionService,
                                   DiagnosisReportService diagnosisReportService,
                                   LearningPlanService learningPlanService,
                                   DiscussionTurnService discussionTurnService,
                                   ResourceBundleService resourceBundleService,
                                   ResourceProvider resourceProvider,
                                   ResourceReviewProvider resourceReviewProvider,
                                   StringRedisTemplate stringRedisTemplate,
                                   SseEmitterManager sseEmitterManager,
                                   ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.diagnosisReportService = diagnosisReportService;
        this.learningPlanService = learningPlanService;
        this.discussionTurnService = discussionTurnService;
        this.resourceBundleService = resourceBundleService;
        this.resourceProvider = resourceProvider;
        this.resourceReviewProvider = resourceReviewProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    @Override
    public StructuredResourceBundleResponse getResourceBundle(Long studySessionId) {
        requireStudySession(studySessionId);
        ResourceBundleEntity resourceBundleEntity = loadResourceBundle(studySessionId);
        if (resourceBundleEntity == null) {
            return null;
        }
        return readResourceBundle(resourceBundleEntity.getContentSnapshot());
    }

    /**
     * 根据诊断、规划和讨论重新生成资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructuredResourceBundleResponse regenerateResourceBundle(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        DiagnosisReportEntity diagnosisReportEntity = requireDiagnosisReport(studySessionId);
        LearningPlanEntity learningPlanEntity = requireLearningPlan(studySessionId);
        List<DiscussionTurnEntity> discussionTurns = loadDiscussionTurns(studySessionId);
        if (discussionTurns.isEmpty()) {
            throw new IllegalStateException("资源生成依赖讨论记录，请先完成深度讨论");
        }
        StructuredDiagnosisResultResponse diagnosisResult = readDiagnosisResult(diagnosisReportEntity.getReportContent());
        StructuredLearningPlanResponse learningPlan = readLearningPlan(learningPlanEntity.getRecommendedSteps());
        StructuredDiscussionResultResponse discussionResult = toDiscussionResult(discussionTurns);
        StructuredResourceBundleResponse resourceBundle = generateReviewedResource(diagnosisResult, learningPlan, discussionResult);
        saveResourceBundle(studySessionEntity, learningPlanEntity, discussionTurns, resourceBundle);
        writeResourceCache(studySessionEntity, resourceBundle);
        pushResourceEvent(studySessionEntity, "resource-generated", "资源包已根据诊断、规划和讨论生成");
        pushResourceEvent(studySessionEntity, "resource-reviewed", "资源包审核结果：" + resourceBundle.getReviewStatus());
        return resourceBundle;
    }

    private StructuredResourceBundleResponse generateReviewedResource(StructuredDiagnosisResultResponse diagnosisResult,
                                                                      StructuredLearningPlanResponse learningPlan,
                                                                      StructuredDiscussionResultResponse discussionResult) {
        StructuredResourceBundleResponse resourceBundle = null;
        ResourceReviewResultResponse reviewResult = null;
        for (int retryCount = 0; retryCount <= MAX_RETRY_COUNT; retryCount++) {
            resourceBundle = resourceProvider.generate(diagnosisResult, learningPlan, discussionResult, retryCount);
            reviewResult = resourceReviewProvider.review(resourceBundle, diagnosisResult, discussionResult);
            applyReviewResult(resourceBundle, reviewResult);
            if (Boolean.TRUE.equals(reviewResult.getPassed())) {
                break;
            }
        }
        return resourceBundle;
    }

    private void applyReviewResult(StructuredResourceBundleResponse resourceBundle,
                                   ResourceReviewResultResponse reviewResult) {
        resourceBundle.setReviewStatus(Boolean.TRUE.equals(reviewResult.getPassed()) ? "PASSED" : "FAILED");
        resourceBundle.setReviewIssues(reviewResult.getIssues());
        resourceBundle.setRetryCount(reviewResult.getRetryCount());
        resourceBundle.setReviewedAt(reviewResult.getReviewedAt());
    }

    private void saveResourceBundle(StudySessionEntity studySessionEntity,
                                    LearningPlanEntity learningPlanEntity,
                                    List<DiscussionTurnEntity> discussionTurns,
                                    StructuredResourceBundleResponse resourceBundle) {
        ResourceBundleEntity resourceBundleEntity = loadResourceBundle(studySessionEntity.getId());
        boolean newResource = resourceBundleEntity == null;
        if (newResource) {
            resourceBundleEntity = new ResourceBundleEntity();
            resourceBundleEntity.setStudySessionId(studySessionEntity.getId());
        }
        resourceBundleEntity.setLearningPlanId(learningPlanEntity.getId());
        resourceBundleEntity.setDiscussionTurnId(resolveLatestDiscussionTurnId(discussionTurns));
        resourceBundleEntity.setResourceStatus(ResourceBundleStatusEnum.GENERATED.name());
        resourceBundleEntity.setBundleTitle(resourceBundle.getTitle());
        resourceBundleEntity.setBundleType(resourceBundle.getResourceType());
        resourceBundleEntity.setBundleSummary(resolveBundleSummary(resourceBundle));
        resourceBundleEntity.setContentSnapshot(writeResourceBundle(resourceBundle));
        if (newResource) {
            resourceBundleService.save(resourceBundleEntity);
        } else {
            resourceBundleService.updateById(resourceBundleEntity);
        }
    }

    private void writeResourceCache(StudySessionEntity studySessionEntity,
                                    StructuredResourceBundleResponse resourceBundle) {
        String stateKey = RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("resourceReady", "true");
        stateValueMap.put("resourceReviewStatus", resourceBundle.getReviewStatus());
        stateValueMap.put("resourceRetryCount", String.valueOf(resourceBundle.getRetryCount()));
        stateValueMap.put("resourceType", resourceBundle.getResourceType());
        stateValueMap.put("resourceDifficultyLevel", resourceBundle.getDifficultyLevel());
        stateValueMap.put("resourceTitle", resourceBundle.getTitle());
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("targetKnowledgePointId", String.valueOf(resourceBundle.getTargetKnowledgePointId()));
        sharedValueMap.put("currentStage", studySessionEntity.getCurrentStage());
        sharedValueMap.put("resourceBundle", writeResourceBundle(resourceBundle));
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void pushResourceEvent(StudySessionEntity studySessionEntity,
                                   String eventName,
                                   String message) {
        LearningSessionStageEventResponse eventResponse = new LearningSessionStageEventResponse();
        eventResponse.setStudySessionId(studySessionEntity.getId());
        eventResponse.setSessionNo(studySessionEntity.getSessionNo());
        eventResponse.setCurrentStage(LearningSessionFlowStageEnum.COMPLETED.name());
        eventResponse.setSessionStatus(studySessionEntity.getSessionStatus());
        eventResponse.setMessage(message);
        eventResponse.setEventTime(LocalDateTime.now());
        try {
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("资源 SSE 事件推送失败", exception);
        }
    }

    private StructuredDiscussionResultResponse toDiscussionResult(List<DiscussionTurnEntity> discussionTurns) {
        StructuredDiscussionResultResponse result = new StructuredDiscussionResultResponse();
        List<StructuredDiscussionMessageResponse> messages = new ArrayList<>();
        for (DiscussionTurnEntity discussionTurn : discussionTurns) {
            StructuredDiscussionMessageResponse message = readDiscussionMessage(discussionTurn.getAnswerText());
            if (message != null) {
                messages.add(message);
            }
        }
        if (!messages.isEmpty()) {
            result.setSessionId(messages.get(0).getSessionId());
            result.setTargetKnowledgePointId(messages.get(0).getTargetKnowledgePointId());
            result.setDiscussionFocus(messages.stream()
                    .map(StructuredDiscussionMessageResponse::getDiscussionFocus)
                    .distinct()
                    .toList());
            result.setMessages(messages);
            StructuredDiscussionMessageResponse lastMessage = messages.get(messages.size() - 1);
            result.setSynthesisConclusion(lastMessage.getSynthesisConclusion());
            result.setNextAction(lastMessage.getNextAction());
            result.setSkipped("跳过深度讨论".equals(messages.get(0).getArgumentTitle()));
            result.setSkipReason(Boolean.TRUE.equals(result.getSkipped()) ? messages.get(0).getArgumentContent() : null);
        }
        if (result.getSynthesisConclusion() == null || result.getSynthesisConclusion().isBlank()) {
            result.setSynthesisConclusion(resolveFallbackDiscussionSummary(messages));
        }
        return result;
    }

    private String resolveFallbackDiscussionSummary(List<StructuredDiscussionMessageResponse> messages) {
        if (messages.isEmpty()) {
            return "";
        }
        StructuredDiscussionMessageResponse lastMessage = messages.get(messages.size() - 1);
        return lastMessage.getArgumentContent() == null ? "" : lastMessage.getArgumentContent();
    }

    private Long resolveLatestDiscussionTurnId(List<DiscussionTurnEntity> discussionTurns) {
        return discussionTurns.stream()
                .max(Comparator.comparing(DiscussionTurnEntity::getTurnNo))
                .map(DiscussionTurnEntity::getId)
                .orElse(null);
    }

    private String resolveBundleSummary(StructuredResourceBundleResponse resourceBundle) {
        String summary = resourceBundle.getDiscussionSummary();
        if (summary == null || summary.isBlank()) {
            summary = resourceBundle.getExplanation();
        }
        if (summary == null) {
            return "";
        }
        return summary.length() <= 180 ? summary : summary.substring(0, 180);
    }

    private StudySessionEntity requireStudySession(Long studySessionId) {
        StudySessionEntity studySessionEntity = studySessionService.getById(studySessionId);
        if (studySessionEntity == null) {
            throw new IllegalArgumentException("学习会话不存在，studySessionId=" + studySessionId);
        }
        return studySessionEntity;
    }

    private DiagnosisReportEntity requireDiagnosisReport(Long studySessionId) {
        DiagnosisReportEntity diagnosisReportEntity = diagnosisReportService.getOne(QueryWrapper.create()
                .from(DiagnosisReportEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (diagnosisReportEntity == null) {
            throw new IllegalStateException("资源生成依赖诊断结果，请先完成诊断");
        }
        return diagnosisReportEntity;
    }

    private LearningPlanEntity requireLearningPlan(Long studySessionId) {
        LearningPlanEntity learningPlanEntity = learningPlanService.getOne(QueryWrapper.create()
                .from(LearningPlanEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (learningPlanEntity == null) {
            throw new IllegalStateException("资源生成依赖学习规划，请先生成学习规划");
        }
        return learningPlanEntity;
    }

    private ResourceBundleEntity loadResourceBundle(Long studySessionId) {
        return resourceBundleService.getOne(QueryWrapper.create()
                .from(ResourceBundleEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private List<DiscussionTurnEntity> loadDiscussionTurns(Long studySessionId) {
        return discussionTurnService.list(QueryWrapper.create()
                .from(DiscussionTurnEntity.class)
                .where("study_session_id = ?", studySessionId)
                .orderBy("turn_no", true));
    }

    private StructuredDiagnosisResultResponse readDiagnosisResult(String reportContent) {
        try {
            return objectMapper.readValue(reportContent, StructuredDiagnosisResultResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("资源生成读取结构化诊断结果失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String planContent) {
        try {
            return objectMapper.readValue(planContent, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("资源生成读取结构化学习规划失败", exception);
        }
    }

    private StructuredDiscussionMessageResponse readDiscussionMessage(String messageContent) {
        try {
            return objectMapper.readValue(messageContent, StructuredDiscussionMessageResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private String writeResourceBundle(StructuredResourceBundleResponse resourceBundle) {
        try {
            return objectMapper.writeValueAsString(resourceBundle);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化资源包序列化失败", exception);
        }
    }

    private StructuredResourceBundleResponse readResourceBundle(String resourceContent) {
        try {
            return objectMapper.readValue(resourceContent, StructuredResourceBundleResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }
}
