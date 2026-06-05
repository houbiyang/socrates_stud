package com.zhixueban.socrates.session.practice.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.ExerciseItemEntity;
import com.zhixueban.socrates.model.entity.ExerciseRecordEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.ReflectionReportEntity;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.ExerciseItemStatusEnum;
import com.zhixueban.socrates.model.enums.ExerciseRecordStatusEnum;
import com.zhixueban.socrates.model.enums.ReflectionStatusEnum;
import com.zhixueban.socrates.model.enums.StudySessionStatusEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.session.practice.model.dto.ExerciseAnswerItemRequest;
import com.zhixueban.socrates.session.practice.model.dto.ExerciseAnswerSubmitRequest;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseRecordResponse;
import com.zhixueban.socrates.session.practice.model.vo.StructuredReflectionReportResponse;
import com.zhixueban.socrates.session.practice.provider.ExerciseProvider;
import com.zhixueban.socrates.session.practice.provider.ReflectionProvider;
import com.zhixueban.socrates.session.practice.service.PracticeFlowService;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.service.DiagnosisReportService;
import com.zhixueban.socrates.service.DiscussionTurnService;
import com.zhixueban.socrates.service.ExerciseItemService;
import com.zhixueban.socrates.service.ExerciseRecordService;
import com.zhixueban.socrates.service.LearningPlanService;
import com.zhixueban.socrates.service.ReflectionReportService;
import com.zhixueban.socrates.service.ResourceBundleService;
import com.zhixueban.socrates.service.StudySessionService;
import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 练习与反思流程服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class PracticeFlowServiceImpl implements PracticeFlowService {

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
     * 练习题服务。
     */
    private final ExerciseItemService exerciseItemService;

    /**
     * 练习记录服务。
     */
    private final ExerciseRecordService exerciseRecordService;

    /**
     * 反思报告服务。
     */
    private final ReflectionReportService reflectionReportService;

    /**
     * 练习生成 Provider。
     */
    private final ExerciseProvider exerciseProvider;

    /**
     * 反思生成 Provider。
     */
    private final ReflectionProvider reflectionProvider;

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

    public PracticeFlowServiceImpl(StudySessionService studySessionService,
                                   DiagnosisReportService diagnosisReportService,
                                   LearningPlanService learningPlanService,
                                   DiscussionTurnService discussionTurnService,
                                   ResourceBundleService resourceBundleService,
                                   ExerciseItemService exerciseItemService,
                                   ExerciseRecordService exerciseRecordService,
                                   ReflectionReportService reflectionReportService,
                                   ExerciseProvider exerciseProvider,
                                   ReflectionProvider reflectionProvider,
                                   StringRedisTemplate stringRedisTemplate,
                                   SseEmitterManager sseEmitterManager,
                                   ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.diagnosisReportService = diagnosisReportService;
        this.learningPlanService = learningPlanService;
        this.discussionTurnService = discussionTurnService;
        this.resourceBundleService = resourceBundleService;
        this.exerciseItemService = exerciseItemService;
        this.exerciseRecordService = exerciseRecordService;
        this.reflectionReportService = reflectionReportService;
        this.exerciseProvider = exerciseProvider;
        this.reflectionProvider = reflectionProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    @Override
    public List<StructuredExerciseItemResponse> getExerciseItems(Long studySessionId) {
        ResourceBundleEntity resourceBundleEntity = requireResourceBundle(studySessionId);
        return loadExerciseItems(resourceBundleEntity.getId()).stream()
                .map(this::toExerciseItemResponse)
                .toList();
    }

    /**
     * 根据前置链路生成练习题。
     *
     * @param studySessionId 学习会话主键
     * @return 练习题列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<StructuredExerciseItemResponse> generateExerciseItems(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        DiagnosisReportEntity diagnosisReportEntity = requireDiagnosisReport(studySessionId);
        LearningPlanEntity learningPlanEntity = requireLearningPlan(studySessionId);
        ResourceBundleEntity resourceBundleEntity = requireResourceBundle(studySessionId);
        StructuredDiagnosisResultResponse diagnosisResult = readDiagnosisResult(diagnosisReportEntity.getReportContent());
        StructuredLearningPlanResponse learningPlan = readLearningPlan(learningPlanEntity.getRecommendedSteps());
        StructuredDiscussionResultResponse discussionResult = toDiscussionResult(loadDiscussionTurns(studySessionId));
        StructuredResourceBundleResponse resourceBundle = readResourceBundle(resourceBundleEntity.getContentSnapshot());

        List<ExerciseItemEntity> existingItems = loadExerciseItems(resourceBundleEntity.getId());
        if (!existingItems.isEmpty()) {
            return existingItems.stream().map(this::toExerciseItemResponse).toList();
        }

        List<StructuredExerciseItemResponse> generatedItems = exerciseProvider.generate(
                diagnosisResult, learningPlan, discussionResult, resourceBundle);
        List<ExerciseItemEntity> exerciseItemEntities = generatedItems.stream()
                .map(item -> toExerciseItemEntity(resourceBundleEntity, item))
                .toList();
        exerciseItemService.saveBatch(exerciseItemEntities);
        List<StructuredExerciseItemResponse> savedItems = loadExerciseItems(resourceBundleEntity.getId()).stream()
                .map(this::toExerciseItemResponse)
                .toList();
        writeExerciseCache(studySessionEntity, savedItems);
        pushPracticeEvent(studySessionEntity, "exercise-generated", "练习题已根据资源包和诊断误区生成");
        return savedItems;
    }

    /**
     * 提交练习答案并生成反思。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 练习记录列表
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public List<StructuredExerciseRecordResponse> submitAnswers(Long studySessionId,
                                                                ExerciseAnswerSubmitRequest request) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        ResourceBundleEntity resourceBundleEntity = requireResourceBundle(studySessionId);
        List<ExerciseItemEntity> exerciseItems = loadExerciseItems(resourceBundleEntity.getId());
        if (exerciseItems.isEmpty()) {
            throw new IllegalStateException("请先生成练习题，再提交答案");
        }
        Map<Long, ExerciseAnswerItemRequest> answerMap = buildAnswerMap(request);
        List<StructuredExerciseRecordResponse> recordResponses = new ArrayList<>();
        for (ExerciseItemEntity exerciseItem : exerciseItems) {
            ExerciseAnswerItemRequest answer = answerMap.get(exerciseItem.getId());
            if (answer == null) {
                continue;
            }
            StructuredExerciseItemResponse item = toExerciseItemResponse(exerciseItem);
            StructuredExerciseRecordResponse record = judgeAnswer(studySessionEntity, item, answer.getSubmittedAnswer());
            ExerciseRecordEntity recordEntity = toExerciseRecordEntity(
                    studySessionEntity, resourceBundleEntity, exerciseItem, record, request);
            exerciseRecordService.save(recordEntity);
            record.setExerciseRecordId(recordEntity.getId());
            recordResponses.add(record);
        }
        if (recordResponses.isEmpty()) {
            throw new IllegalStateException("没有可写入的练习作答记录，不能生成反思报告");
        }
        writeExerciseRecordCache(studySessionEntity, recordResponses);
        pushPracticeEvent(studySessionEntity, "exercise-answer-submitted", "练习答案已提交并完成判题");
        StructuredReflectionReportResponse reflectionReport = generateAndSaveReflection(studySessionEntity, recordResponses);
        completeStudySession(studySessionEntity, reflectionReport);
        writeReflectionCache(studySessionEntity, reflectionReport);
        pushPracticeEvent(studySessionEntity, "mastery-updated", "练习后掌握度已更新为 " + reflectionReport.getMasteryAfter());
        pushPracticeEvent(studySessionEntity, "reflection-completed", "反思报告已基于练习记录生成");
        pushPracticeEvent(studySessionEntity, "session-completed", "完整学习会话已完成");
        return recordResponses;
    }

    /**
     * 查询练习记录。
     *
     * @param studySessionId 学习会话主键
     * @return 练习记录列表
     */
    @Override
    public List<StructuredExerciseRecordResponse> getExerciseRecords(Long studySessionId) {
        requireStudySession(studySessionId);
        return loadExerciseRecords(studySessionId).stream()
                .map(this::toExerciseRecordResponse)
                .toList();
    }

    /**
     * 查询反思报告。
     *
     * @param studySessionId 学习会话主键
     * @return 反思报告
     */
    @Override
    public StructuredReflectionReportResponse getReflectionReport(Long studySessionId) {
        requireStudySession(studySessionId);
        ReflectionReportEntity reflectionReportEntity = loadReflectionReport(studySessionId);
        if (reflectionReportEntity == null) {
            return null;
        }
        return readReflectionReport(reflectionReportEntity.getReflectionContent());
    }

    private StructuredReflectionReportResponse generateAndSaveReflection(StudySessionEntity studySessionEntity,
                                                                         List<StructuredExerciseRecordResponse> recordResponses) {
        DiagnosisReportEntity diagnosisReportEntity = requireDiagnosisReport(studySessionEntity.getId());
        LearningPlanEntity learningPlanEntity = requireLearningPlan(studySessionEntity.getId());
        ResourceBundleEntity resourceBundleEntity = requireResourceBundle(studySessionEntity.getId());
        StructuredReflectionReportResponse reflectionReport = reflectionProvider.generate(
                readDiagnosisResult(diagnosisReportEntity.getReportContent()),
                readLearningPlan(learningPlanEntity.getRecommendedSteps()),
                toDiscussionResult(loadDiscussionTurns(studySessionEntity.getId())),
                readResourceBundle(resourceBundleEntity.getContentSnapshot()),
                loadExerciseItems(resourceBundleEntity.getId()).stream().map(this::toExerciseItemResponse).toList(),
                recordResponses
        );
        ReflectionReportEntity reflectionReportEntity = loadReflectionReport(studySessionEntity.getId());
        boolean newReport = reflectionReportEntity == null;
        if (newReport) {
            reflectionReportEntity = new ReflectionReportEntity();
            reflectionReportEntity.setStudySessionId(studySessionEntity.getId());
        }
        reflectionReportEntity.setLearningPlanId(learningPlanEntity.getId());
        reflectionReportEntity.setReflectionStatus(ReflectionStatusEnum.COMPLETED.name());
        reflectionReportEntity.setMasterySummary("练习前 " + reflectionReport.getMasteryBefore() + "，练习后 " + reflectionReport.getMasteryAfter());
        reflectionReportEntity.setRemainingIssueSummary(String.join(",", reflectionReport.getRemainingMisconceptions()));
        reflectionReportEntity.setNextActionSummary(reflectionReport.getNextStepSuggestion());
        reflectionReportEntity.setReflectionContent(writeReflectionReport(reflectionReport));
        if (newReport) {
            reflectionReportService.save(reflectionReportEntity);
        } else {
            reflectionReportService.updateById(reflectionReportEntity);
        }
        return reflectionReport;
    }

    private void completeStudySession(StudySessionEntity studySessionEntity,
                                      StructuredReflectionReportResponse reflectionReport) {
        studySessionEntity.setCurrentStage(LearningSessionFlowStageEnum.COMPLETED.name());
        studySessionEntity.setSessionStatus(StudySessionStatusEnum.COMPLETED.name());
        studySessionEntity.setLatestSummary("反思报告已生成，练习后掌握度：" + reflectionReport.getMasteryAfter());
        studySessionEntity.setFinishedTime(LocalDateTime.now());
        studySessionService.updateById(studySessionEntity);
    }

    private StructuredExerciseRecordResponse judgeAnswer(StudySessionEntity studySessionEntity,
                                                         StructuredExerciseItemResponse item,
                                                         String submittedAnswer) {
        boolean correct = item.getCorrectAnswer() != null
                && item.getCorrectAnswer().equalsIgnoreCase(nullToBlank(submittedAnswer).trim());
        StructuredExerciseRecordResponse record = new StructuredExerciseRecordResponse();
        record.setSessionId(studySessionEntity.getId());
        record.setExerciseItemId(item.getExerciseItemId());
        record.setSubmittedAnswer(submittedAnswer);
        record.setCorrectAnswer(item.getCorrectAnswer());
        record.setCorrect(correct);
        record.setScore(correct ? 1D : 0D);
        record.setErrorType(correct ? "NONE" : "OBJECTIVE_CHOICE_ERROR");
        record.setMisconceptionHit(correct ? null : item.getMisconceptionTarget());
        record.setFeedback(correct ? "作答正确，已完成该误区的最小纠偏验证" : "作答错误，请回到资源包纠偏说明重新区分合力、速度和加速度");
        record.setSubmittedAt(LocalDateTime.now());
        return record;
    }

    private ExerciseItemEntity toExerciseItemEntity(ResourceBundleEntity resourceBundleEntity,
                                                    StructuredExerciseItemResponse item) {
        item.setResourceBundleId(resourceBundleEntity.getId());
        ExerciseItemEntity entity = new ExerciseItemEntity();
        entity.setResourceBundleId(resourceBundleEntity.getId());
        entity.setPrimaryKnowledgePointId(item.getTargetKnowledgePointId());
        entity.setItemType(item.getQuestionType());
        entity.setDifficultyLevel(item.getDifficultyLevel());
        entity.setStemText(item.getQuestionStem());
        entity.setReferenceAnswer(item.getCorrectAnswer());
        entity.setAnalysisContent(writeExerciseItem(item));
        entity.setItemStatus(ExerciseItemStatusEnum.PUBLISHED.name());
        return entity;
    }

    private StructuredExerciseItemResponse toExerciseItemResponse(ExerciseItemEntity entity) {
        StructuredExerciseItemResponse item = readExerciseItem(entity.getAnalysisContent());
        if (item == null) {
            item = new StructuredExerciseItemResponse();
            item.setQuestionStem(entity.getStemText());
            item.setCorrectAnswer(entity.getReferenceAnswer());
            item.setExplanation(entity.getAnalysisContent());
        }
        item.setExerciseItemId(entity.getId());
        item.setResourceBundleId(entity.getResourceBundleId());
        item.setTargetKnowledgePointId(entity.getPrimaryKnowledgePointId());
        item.setQuestionType(entity.getItemType());
        item.setDifficultyLevel(entity.getDifficultyLevel());
        item.setCreatedAt(entity.getCreatedTime());
        return item;
    }

    private ExerciseRecordEntity toExerciseRecordEntity(StudySessionEntity studySessionEntity,
                                                        ResourceBundleEntity resourceBundleEntity,
                                                        ExerciseItemEntity exerciseItem,
                                                        StructuredExerciseRecordResponse record,
                                                        ExerciseAnswerSubmitRequest request) {
        ExerciseRecordEntity entity = new ExerciseRecordEntity();
        entity.setStudySessionId(studySessionEntity.getId());
        entity.setExerciseItemId(exerciseItem.getId());
        entity.setResourceBundleId(resourceBundleEntity.getId());
        entity.setStudentId(studySessionEntity.getStudentId());
        entity.setRecordStatus(ExerciseRecordStatusEnum.COMPLETED.name());
        entity.setAnswerResult(Boolean.TRUE.equals(record.getCorrect()) ? "CORRECT" : "WRONG");
        entity.setStudentAnswer(writeExerciseRecord(record));
        entity.setAnswerDurationSeconds(request == null ? null : request.getAnswerDurationSeconds());
        entity.setLinkedKnowledgeCode(record.getMisconceptionHit());
        return entity;
    }

    private StructuredExerciseRecordResponse toExerciseRecordResponse(ExerciseRecordEntity entity) {
        StructuredExerciseRecordResponse record = readExerciseRecord(entity.getStudentAnswer());
        if (record == null) {
            record = new StructuredExerciseRecordResponse();
            record.setSubmittedAnswer(entity.getStudentAnswer());
            record.setCorrect("CORRECT".equals(entity.getAnswerResult()));
        }
        record.setExerciseRecordId(entity.getId());
        record.setSessionId(entity.getStudySessionId());
        record.setExerciseItemId(entity.getExerciseItemId());
        record.setSubmittedAt(entity.getCreatedTime());
        return record;
    }

    private void writeExerciseCache(StudySessionEntity studySessionEntity,
                                    List<StructuredExerciseItemResponse> items) {
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("exerciseReady", "true");
        stateValueMap.put("exerciseItemCount", String.valueOf(items.size()));
        stateValueMap.put("practiceStatus", "WAITING_ANSWER");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        keepExistingFallbackStages(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId(), stateValueMap);
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId(), stateValueMap);
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("exerciseItems", writeObject(items));
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId(), sharedValueMap);
    }

    private void writeExerciseRecordCache(StudySessionEntity studySessionEntity,
                                          List<StructuredExerciseRecordResponse> records) {
        double accuracy = records.stream().filter(record -> Boolean.TRUE.equals(record.getCorrect())).count() / (double) records.size();
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("exerciseSubmitted", "true");
        stateValueMap.put("exerciseRecordCount", String.valueOf(records.size()));
        stateValueMap.put("exerciseAccuracy", String.valueOf(round(accuracy)));
        stateValueMap.put("practiceStatus", "ANSWER_SUBMITTED");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId(), stateValueMap);
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("exerciseRecords", writeObject(records));
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId(), sharedValueMap);
    }

    private void writeReflectionCache(StudySessionEntity studySessionEntity,
                                      StructuredReflectionReportResponse reflectionReport) {
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("reflectionReady", "true");
        stateValueMap.put("masteryBefore", String.valueOf(reflectionReport.getMasteryBefore()));
        stateValueMap.put("masteryAfter", String.valueOf(reflectionReport.getMasteryAfter()));
        stateValueMap.put("currentStage", LearningSessionFlowStageEnum.COMPLETED.name());
        stateValueMap.put("sessionStatus", StudySessionStatusEnum.COMPLETED.name());
        stateValueMap.put("canAdvance", "false");
        stateValueMap.put("nextStage", "");
        stateValueMap.put("latestSummary", "反思报告已生成，练习后掌握度：" + reflectionReport.getMasteryAfter());
        stateValueMap.put("practiceStatus", "REFLECTION_COMPLETED");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        keepExistingFallbackStages(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId(), stateValueMap);
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId(), stateValueMap);
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("reflectionReport", writeReflectionReport(reflectionReport));
        stringRedisTemplate.opsForHash().putAll(RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId(), sharedValueMap);
    }

    private void pushPracticeEvent(StudySessionEntity studySessionEntity,
                                   String eventName,
                                   String message) {
        LearningSessionStageEventResponse eventResponse = new LearningSessionStageEventResponse();
        eventResponse.setStudySessionId(studySessionEntity.getId());
        eventResponse.setSessionNo(studySessionEntity.getSessionNo());
        eventResponse.setCurrentStage(studySessionEntity.getCurrentStage());
        eventResponse.setSessionStatus(studySessionEntity.getSessionStatus());
        eventResponse.setMessage(message);
        eventResponse.setEventTime(LocalDateTime.now());
        try {
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("练习与反思 SSE 事件推送失败", exception);
        }
    }

    private Map<Long, ExerciseAnswerItemRequest> buildAnswerMap(ExerciseAnswerSubmitRequest request) {
        if (request == null || request.getAnswers() == null) {
            return Map.of();
        }
        return request.getAnswers().stream()
                .filter(answer -> answer.getExerciseItemId() != null)
                .collect(Collectors.toMap(ExerciseAnswerItemRequest::getExerciseItemId, Function.identity(), (oldValue, newValue) -> newValue));
    }

    private StudySessionEntity requireStudySession(Long studySessionId) {
        StudySessionEntity entity = studySessionService.getById(studySessionId);
        if (entity == null) {
            throw new IllegalArgumentException("学习会话不存在，studySessionId=" + studySessionId);
        }
        return entity;
    }

    private DiagnosisReportEntity requireDiagnosisReport(Long studySessionId) {
        DiagnosisReportEntity entity = diagnosisReportService.getOne(QueryWrapper.create()
                .from(DiagnosisReportEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (entity == null) {
            throw new IllegalStateException("练习生成依赖诊断结果，请先完成诊断");
        }
        return entity;
    }

    private LearningPlanEntity requireLearningPlan(Long studySessionId) {
        LearningPlanEntity entity = learningPlanService.getOne(QueryWrapper.create()
                .from(LearningPlanEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (entity == null) {
            throw new IllegalStateException("练习生成依赖学习规划，请先完成规划");
        }
        return entity;
    }

    private ResourceBundleEntity requireResourceBundle(Long studySessionId) {
        ResourceBundleEntity entity = resourceBundleService.getOne(QueryWrapper.create()
                .from(ResourceBundleEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (entity == null) {
            throw new IllegalStateException("练习生成依赖资源包，请先完成资源生成");
        }
        return entity;
    }

    private List<DiscussionTurnEntity> loadDiscussionTurns(Long studySessionId) {
        return discussionTurnService.list(QueryWrapper.create()
                .from(DiscussionTurnEntity.class)
                .where("study_session_id = ?", studySessionId)
                .orderBy("turn_no", true));
    }

    private List<ExerciseItemEntity> loadExerciseItems(Long resourceBundleId) {
        return exerciseItemService.list(QueryWrapper.create()
                .from(ExerciseItemEntity.class)
                .where("resource_bundle_id = ?", resourceBundleId)
                .orderBy("id", true));
    }

    private List<ExerciseRecordEntity> loadExerciseRecords(Long studySessionId) {
        return exerciseRecordService.list(QueryWrapper.create()
                .from(ExerciseRecordEntity.class)
                .where("study_session_id = ?", studySessionId)
                .orderBy("id", true));
    }

    private ReflectionReportEntity loadReflectionReport(Long studySessionId) {
        return reflectionReportService.getOne(QueryWrapper.create()
                .from(ReflectionReportEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private StructuredDiscussionResultResponse toDiscussionResult(List<DiscussionTurnEntity> discussionTurns) {
        StructuredDiscussionResultResponse result = new StructuredDiscussionResultResponse();
        List<StructuredDiscussionMessageResponse> messages = new ArrayList<>();
        for (DiscussionTurnEntity discussionTurn : discussionTurns) {
            StructuredDiscussionMessageResponse message = readObject(discussionTurn.getAnswerText(), StructuredDiscussionMessageResponse.class);
            if (message != null) {
                messages.add(message);
            }
        }
        result.setMessages(messages);
        if (!messages.isEmpty()) {
            result.setSessionId(messages.get(0).getSessionId());
            result.setTargetKnowledgePointId(messages.get(0).getTargetKnowledgePointId());
            result.setDiscussionFocus(messages.stream().map(StructuredDiscussionMessageResponse::getDiscussionFocus).distinct().toList());
            StructuredDiscussionMessageResponse lastMessage = messages.get(messages.size() - 1);
            result.setSynthesisConclusion(lastMessage.getSynthesisConclusion() == null ? lastMessage.getArgumentContent() : lastMessage.getSynthesisConclusion());
            result.setNextAction(lastMessage.getNextAction());
        }
        return result;
    }

    private StructuredDiagnosisResultResponse readDiagnosisResult(String content) {
        return readRequiredObject(content, StructuredDiagnosisResultResponse.class, "读取结构化诊断结果失败");
    }

    private StructuredLearningPlanResponse readLearningPlan(String content) {
        return readRequiredObject(content, StructuredLearningPlanResponse.class, "读取结构化学习规划失败");
    }

    private StructuredResourceBundleResponse readResourceBundle(String content) {
        return readRequiredObject(content, StructuredResourceBundleResponse.class, "读取结构化资源包失败");
    }

    private String writeExerciseItem(StructuredExerciseItemResponse item) {
        return writeObject(item);
    }

    private StructuredExerciseItemResponse readExerciseItem(String content) {
        return readObject(content, StructuredExerciseItemResponse.class);
    }

    private String writeExerciseRecord(StructuredExerciseRecordResponse record) {
        return writeObject(record);
    }

    private StructuredExerciseRecordResponse readExerciseRecord(String content) {
        return readObject(content, StructuredExerciseRecordResponse.class);
    }

    private String writeReflectionReport(StructuredReflectionReportResponse report) {
        return writeObject(report);
    }

    private StructuredReflectionReportResponse readReflectionReport(String content) {
        return readObject(content, StructuredReflectionReportResponse.class);
    }

    private String writeObject(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化练习与反思内容序列化失败", exception);
        }
    }

    private <T> T readRequiredObject(String content,
                                     Class<T> targetType,
                                     String message) {
        try {
            return objectMapper.readValue(content, targetType);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException(message, exception);
        }
    }

    private <T> T readObject(String content,
                             Class<T> targetType) {
        try {
            return objectMapper.readValue(content, targetType);
        } catch (Exception exception) {
            return null;
        }
    }

    private double round(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private void keepExistingFallbackStages(String stateKey,
                                            Map<String, String> stateValueMap) {
        Object existingFallbackStages = stringRedisTemplate.opsForHash().get(stateKey, "fallbackStages");
        if (existingFallbackStages != null && !String.valueOf(existingFallbackStages).isBlank()) {
            stateValueMap.put("fallbackStages", String.valueOf(existingFallbackStages));
        }
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }
}
