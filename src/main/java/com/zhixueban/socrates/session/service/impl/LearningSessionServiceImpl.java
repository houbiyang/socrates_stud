package com.zhixueban.socrates.session.service.impl;

import com.mybatisflex.core.query.QueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.common.StudySessionCacheState;
import com.zhixueban.socrates.config.AiProperties;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.ExerciseItemEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.model.entity.StudentEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.AccountStatusEnum;
import com.zhixueban.socrates.model.enums.DiagnosisStatusEnum;
import com.zhixueban.socrates.model.enums.DiscussionRoleEnum;
import com.zhixueban.socrates.model.enums.ExerciseItemStatusEnum;
import com.zhixueban.socrates.model.enums.LearningPlanStatusEnum;
import com.zhixueban.socrates.model.enums.PhysicsLevelEnum;
import com.zhixueban.socrates.model.enums.ResourceBundleStatusEnum;
import com.zhixueban.socrates.model.enums.StudySessionStatusEnum;
import com.zhixueban.socrates.session.agent.model.dto.AgentExecutionResult;
import com.zhixueban.socrates.session.agent.model.dto.LearningSessionSharedState;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.model.dto.LearningSessionCreateRequest;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.DeterministicFactsResponse;
import com.zhixueban.socrates.session.model.vo.DiagnosisReportSummaryResponse;
import com.zhixueban.socrates.session.model.vo.DiscussionTurnResponse;
import com.zhixueban.socrates.session.model.vo.LearningPlanSummaryResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionAgentPlaceholderResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionDetailResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionOperateResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionStateResponse;
import com.zhixueban.socrates.session.model.vo.ProviderSummaryResponse;
import com.zhixueban.socrates.session.orchestrator.AgentOrchestrator;
import com.zhixueban.socrates.session.orchestrator.model.LearningSessionRuntimeContext;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.service.LearningSessionService;
import com.zhixueban.socrates.service.DiagnosisReportService;
import com.zhixueban.socrates.service.DiscussionTurnService;
import com.zhixueban.socrates.service.ExerciseItemService;
import com.zhixueban.socrates.service.LearningPlanService;
import com.zhixueban.socrates.service.ResourceBundleService;
import com.zhixueban.socrates.service.StudentService;
import com.zhixueban.socrates.service.StudySessionService;
import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 学习会话服务实现。
 *
 * <p>当前保持第三阶段对外接口不变，内部改为由协调器驱动占位流程。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class LearningSessionServiceImpl implements LearningSessionService {

    /**
     * 默认学科名称。
     */
    private static final String DEFAULT_SUBJECT_NAME = "高中物理";

    /**
     * 默认模块名称。
     */
    private static final String DEFAULT_MODULE_NAME = "力学基础";

    /**
     * 默认学生编号。
     */
    private static final String DEFAULT_STUDENT_NO = "MVP-STUDENT-001";

    /**
     * 默认目标知识点主键。
     */
    private static final Long DEFAULT_TARGET_KNOWLEDGE_POINT_ID = 1L;

    /**
     * 时间格式化器。
     */
    private static final DateTimeFormatter SESSION_NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /**
     * 学习会话服务。
     */
    private final StudySessionService studySessionService;

    /**
     * 学生服务。
     */
    private final StudentService studentService;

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
     * Redis 模板。
     */
    private final StringRedisTemplate stringRedisTemplate;

    /**
     * AI 配置。
     */
    private final AiProperties aiProperties;

    /**
     * SSE 连接管理器。
     */
    private final SseEmitterManager sseEmitterManager;

    /**
     * Agent 协调器。
     */
    private final AgentOrchestrator agentOrchestrator;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    public LearningSessionServiceImpl(StudySessionService studySessionService,
                                      StudentService studentService,
                                      DiagnosisReportService diagnosisReportService,
                                      LearningPlanService learningPlanService,
                                      DiscussionTurnService discussionTurnService,
                                      ResourceBundleService resourceBundleService,
                                      ExerciseItemService exerciseItemService,
                                      StringRedisTemplate stringRedisTemplate,
                                      AiProperties aiProperties,
                                      SseEmitterManager sseEmitterManager,
                                      AgentOrchestrator agentOrchestrator,
                                      ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.studentService = studentService;
        this.diagnosisReportService = diagnosisReportService;
        this.learningPlanService = learningPlanService;
        this.discussionTurnService = discussionTurnService;
        this.resourceBundleService = resourceBundleService;
        this.exerciseItemService = exerciseItemService;
        this.stringRedisTemplate = stringRedisTemplate;
        this.aiProperties = aiProperties;
        this.sseEmitterManager = sseEmitterManager;
        this.agentOrchestrator = agentOrchestrator;
        this.objectMapper = objectMapper;
    }

    /**
     * 创建学习会话。
     *
     * @param request 创建请求
     * @return 操作响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningSessionOperateResponse createSession(LearningSessionCreateRequest request) {
        StudentEntity studentEntity = resolveStudent(request);
        StudySessionEntity studySessionEntity = new StudySessionEntity();
        studySessionEntity.setSessionNo(generateSessionNo());
        studySessionEntity.setStudentId(studentEntity.getId());
        studySessionEntity.setSubjectName(DEFAULT_SUBJECT_NAME);
        studySessionEntity.setModuleName(DEFAULT_MODULE_NAME);
        studySessionEntity.setSessionStatus(StudySessionStatusEnum.PENDING.name());
        studySessionEntity.setCurrentStage(LearningSessionFlowStageEnum.CREATED.name());
        studySessionEntity.setTargetSummary(resolveTargetSummary(request));
        studySessionEntity.setLatestSummary("学习会话已创建，等待进入诊断阶段");
        studySessionEntity.setStartedTime(LocalDateTime.now());
        studySessionService.save(studySessionEntity);

        StudySessionCacheState cacheState = buildCacheState(
                studySessionEntity,
                LearningSessionFlowStageEnum.CREATED,
                0,
                true,
                LearningSessionFlowStageEnum.DIAGNOSING.name(),
                studySessionEntity.getLatestSummary(),
                DEFAULT_TARGET_KNOWLEDGE_POINT_ID,
                1
        );
        writeSessionCache(cacheState);
        pushStageEvent(studySessionEntity, cacheState, "学习会话创建完成");
        return buildOperateResponse(studySessionEntity, cacheState, "学习会话创建成功");
    }

    /**
     * 查询学习会话详情。
     *
     * @param studySessionId 学习会话主键
     * @return 会话详情
     */
    @Override
    public LearningSessionDetailResponse getSessionDetail(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        StudySessionCacheState cacheState = loadOrBuildCacheState(studySessionEntity);
        DiagnosisReportEntity diagnosisReportEntity = loadDiagnosisReport(studySessionId);
        LearningPlanEntity learningPlanEntity = loadLearningPlan(studySessionId);
        List<DiscussionTurnEntity> discussionTurnEntities = loadDiscussionTurns(studySessionId);
        Map<Object, Object> sessionStateMap = loadSessionStateMap(studySessionId);

        LearningSessionDetailResponse response = new LearningSessionDetailResponse();
        response.setStudySessionId(studySessionEntity.getId());
        response.setSessionNo(studySessionEntity.getSessionNo());
        response.setStudentId(studySessionEntity.getStudentId());
        response.setSubjectName(studySessionEntity.getSubjectName());
        response.setModuleName(studySessionEntity.getModuleName());
        response.setTargetSummary(studySessionEntity.getTargetSummary());
        response.setLatestSummary(studySessionEntity.getLatestSummary());
        response.setState(toStateResponse(cacheState));
        response.setDiagnosisReport(toDiagnosisSummary(diagnosisReportEntity));
        response.setLearningPlan(toLearningPlanSummary(learningPlanEntity));
        response.setDiscussionTurns(toDiscussionTurnResponses(discussionTurnEntities));
        response.setProviderSummary(toProviderSummary(sessionStateMap));
        response.setFallbackStages(parseCsvValues(readStateValue(sessionStateMap, "fallbackStages")));
        response.setLastAiErrorSummary(readStateValue(sessionStateMap, "lastAiErrorSummary"));
        response.setDeterministicFacts(toDeterministicFacts());
        response.setAgentPlaceholder(buildAgentPlaceholder(cacheState));
        return response;
    }

    /**
     * 推进学习会话到下一阶段。
     *
     * @param studySessionId 学习会话主键
     * @return 操作响应
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public LearningSessionOperateResponse advanceSession(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        StudySessionCacheState cacheState = loadOrBuildCacheState(studySessionEntity);
        if (LearningSessionFlowStageEnum.COMPLETED.name().equals(cacheState.getCurrentStage())) {
            return buildOperateResponse(studySessionEntity, cacheState, "学习会话已完成，无需继续推进");
        }

        LearningSessionRuntimeContext runtimeContext = buildRuntimeContext(studySessionEntity, cacheState);
        AgentExecutionResult executionResult = agentOrchestrator.advance(runtimeContext);

        updateSessionStage(studySessionEntity,
                LearningSessionFlowStageEnum.valueOf(executionResult.getTargetStage()),
                executionResult.getLatestSummary());
        persistAgentOutputs(studySessionEntity, executionResult);

        StudySessionCacheState updatedCacheState = buildCacheState(
                studySessionEntity,
                LearningSessionFlowStageEnum.valueOf(executionResult.getTargetStage()),
                executionResult.getSharedState().getCurrentProgress().getCurrentTurnNo(),
                executionResult.getCanAdvance(),
                executionResult.getNextStage(),
                executionResult.getLatestSummary(),
                resolveTargetKnowledgePointId(cacheState),
                executionResult.getSharedState().getCacheVersion()
        );
        writeSessionCache(updatedCacheState);
        pushStageEvent(studySessionEntity, updatedCacheState, buildStageEventMessage(executionResult));
        return buildOperateResponse(studySessionEntity, updatedCacheState,
                "会话已推进到 " + executionResult.getTargetStage());
    }

    private LearningSessionRuntimeContext buildRuntimeContext(StudySessionEntity studySessionEntity,
                                                              StudySessionCacheState cacheState) {
        LearningSessionRuntimeContext runtimeContext = new LearningSessionRuntimeContext();
        runtimeContext.setStudySession(studySessionEntity);
        runtimeContext.setStudent(studentService.getById(studySessionEntity.getStudentId()));
        runtimeContext.setCacheState(cacheState);
        runtimeContext.setDiagnosisReport(loadDiagnosisReport(studySessionEntity.getId()));
        runtimeContext.setLearningPlan(loadLearningPlan(studySessionEntity.getId()));
        runtimeContext.setDiscussionTurns(loadDiscussionTurns(studySessionEntity.getId()));
        runtimeContext.setResourceBundle(loadResourceBundle(studySessionEntity.getId()));
        ResourceBundleEntity resourceBundleEntity = runtimeContext.getResourceBundle();
        runtimeContext.setExerciseItems(resourceBundleEntity == null
                ? List.of()
                : loadExerciseItems(resourceBundleEntity.getId()));
        return runtimeContext;
    }

    private void persistAgentOutputs(StudySessionEntity studySessionEntity,
                                     AgentExecutionResult executionResult) {
        LearningSessionSharedState sharedState = executionResult.getSharedState();

        if (sharedState.getDiagnosis() != null && loadDiagnosisReport(studySessionEntity.getId()) == null) {
            DiagnosisReportEntity diagnosisReportEntity = new DiagnosisReportEntity();
            diagnosisReportEntity.setStudySessionId(studySessionEntity.getId());
            diagnosisReportEntity.setStudentId(studySessionEntity.getStudentId());
            diagnosisReportEntity.setDiagnosisStatus(DiagnosisStatusEnum.COMPLETED.name());
            diagnosisReportEntity.setMisunderstandingSummary(sharedState.getDiagnosis().getMisunderstandingSummary());
            diagnosisReportEntity.setAccelerationIssueFlag(sharedState.getDiagnosis().getAccelerationIssueFlag());
            diagnosisReportEntity.setForceAnalysisIssueFlag(sharedState.getDiagnosis().getForceAnalysisIssueFlag());
            diagnosisReportEntity.setSecondLawIssueFlag(sharedState.getDiagnosis().getSecondLawIssueFlag());
            diagnosisReportEntity.setReportContent(sharedState.getDiagnosis().getDiagnosisContent());
            diagnosisReportService.save(diagnosisReportEntity);
        }

        if (sharedState.getLearningPlan() != null && loadLearningPlan(studySessionEntity.getId()) == null) {
            DiagnosisReportEntity diagnosisReportEntity = loadDiagnosisReport(studySessionEntity.getId());
            LearningPlanEntity learningPlanEntity = new LearningPlanEntity();
            learningPlanEntity.setStudySessionId(studySessionEntity.getId());
            learningPlanEntity.setDiagnosisReportId(diagnosisReportEntity == null ? null : diagnosisReportEntity.getId());
            learningPlanEntity.setPlanStatus(LearningPlanStatusEnum.GENERATED.name());
            learningPlanEntity.setPlanTitle(sharedState.getLearningPlan().getPlanTitle());
            learningPlanEntity.setPlanGoal(sharedState.getLearningPlan().getPlanGoal());
            learningPlanEntity.setRecommendedSteps(sharedState.getLearningPlan().getRecommendedSteps());
            learningPlanEntity.setFocusKnowledgeCodes(sharedState.getLearningPlan().getFocusKnowledgeCodes());
            learningPlanService.save(learningPlanEntity);
            writeLearningPlanSharedCache(studySessionEntity, sharedState.getLearningPlan().getRecommendedSteps());
            pushLearningPlanEvent(studySessionEntity, "learning-plan-generated", "学习规划已根据诊断结果生成");
        }

        if (!sharedState.getDiscussionRounds().isEmpty() && loadDiscussionTurns(studySessionEntity.getId()).isEmpty()) {
            LearningPlanEntity learningPlanEntity = loadLearningPlan(studySessionEntity.getId());
            List<DiscussionTurnEntity> discussionTurns = buildDiscussionTurnsFromSharedState(studySessionEntity, learningPlanEntity, sharedState);
            discussionTurnService.saveBatch(discussionTurns);
            writeDiscussionSharedCache(studySessionEntity, sharedState);
            pushDiscussionEvents(studySessionEntity, discussionTurns);
        }

        if (sharedState.getResourceBundle() != null) {
            saveResourceBundleFromSharedState(studySessionEntity, sharedState);
            writeResourceSharedCache(studySessionEntity, sharedState.getResourceBundle());
            pushResourceEvents(studySessionEntity, sharedState.getResourceBundle());
        }

        if (!sharedState.getExerciseItems().isEmpty()) {
            ResourceBundleEntity resourceBundleEntity = loadResourceBundle(studySessionEntity.getId());
            if (resourceBundleEntity != null && loadExerciseItems(resourceBundleEntity.getId()).isEmpty()) {
                saveExerciseItemsFromSharedState(studySessionEntity, resourceBundleEntity, sharedState.getExerciseItems());
                writeExerciseSharedCache(studySessionEntity, sharedState.getExerciseItems());
                pushPracticeEvent(studySessionEntity, "exercise-generated", "练习题已根据资源包和诊断误区生成");
            }
        }
    }

    private List<DiscussionTurnEntity> buildDiscussionTurnsFromSharedState(StudySessionEntity studySessionEntity,
                                                                           LearningPlanEntity learningPlanEntity,
                                                                           LearningSessionSharedState sharedState) {
        List<DiscussionTurnEntity> discussionTurns = new ArrayList<>();
        List<com.zhixueban.socrates.session.agent.model.dto.DiscussionRoundState> roundStates = sharedState.getDiscussionRounds();
        int turnNo = 1;
        for (com.zhixueban.socrates.session.agent.model.dto.DiscussionRoundState roundState : roundStates) {
            for (com.zhixueban.socrates.session.agent.model.dto.DiscussionMessageRecord messageRecord : roundState.getMessageRecords()) {
                DiscussionTurnEntity discussionTurnEntity = new DiscussionTurnEntity();
                discussionTurnEntity.setStudySessionId(studySessionEntity.getId());
                discussionTurnEntity.setLearningPlanId(learningPlanEntity == null ? null : learningPlanEntity.getId());
                discussionTurnEntity.setTurnNo(turnNo++);
                discussionTurnEntity.setSpeakerRole(DiscussionRoleEnum.ASSISTANT.name());
                discussionTurnEntity.setStageCode(LearningSessionFlowStageEnum.DISCUSSING.name());
                discussionTurnEntity.setQuestionText(roundState.getRoundTopic());
                discussionTurnEntity.setAnswerText(messageRecord.getContent());
                discussionTurnEntity.setTurnSummary(messageRecord.getSummary());
                discussionTurns.add(discussionTurnEntity);
            }
        }
        return discussionTurns;
    }

    private void saveResourceBundleFromSharedState(StudySessionEntity studySessionEntity,
                                                   LearningSessionSharedState sharedState) {
        ResourceBundleEntity resourceBundleEntity = loadResourceBundle(studySessionEntity.getId());
        boolean newResource = resourceBundleEntity == null;
        if (newResource) {
            resourceBundleEntity = new ResourceBundleEntity();
            resourceBundleEntity.setStudySessionId(studySessionEntity.getId());
        }
        StructuredResourceBundleResponse resourceBundle = sharedState.getResourceBundle();
        LearningPlanEntity learningPlanEntity = loadLearningPlan(studySessionEntity.getId());
        resourceBundleEntity.setLearningPlanId(learningPlanEntity == null ? null : learningPlanEntity.getId());
        resourceBundleEntity.setDiscussionTurnId(resolveLatestDiscussionTurnId(studySessionEntity.getId()));
        resourceBundleEntity.setResourceStatus(ResourceBundleStatusEnum.GENERATED.name());
        resourceBundleEntity.setBundleTitle(resourceBundle.getTitle());
        resourceBundleEntity.setBundleType(resourceBundle.getResourceType());
        resourceBundleEntity.setBundleSummary(resolveResourceBundleSummary(resourceBundle));
        resourceBundleEntity.setContentSnapshot(writeResourceBundle(resourceBundle));
        if (newResource) {
            resourceBundleService.save(resourceBundleEntity);
        } else {
            resourceBundleService.updateById(resourceBundleEntity);
        }
    }

    private Long resolveLatestDiscussionTurnId(Long studySessionId) {
        List<DiscussionTurnEntity> discussionTurns = loadDiscussionTurns(studySessionId);
        if (discussionTurns.isEmpty()) {
            return null;
        }
        return discussionTurns.get(discussionTurns.size() - 1).getId();
    }

    private String resolveResourceBundleSummary(StructuredResourceBundleResponse resourceBundle) {
        String summary = resourceBundle.getDiscussionSummary();
        if (summary == null || summary.isBlank()) {
            summary = resourceBundle.getExplanation();
        }
        if (summary == null) {
            return "";
        }
        return summary.length() <= 180 ? summary : summary.substring(0, 180);
    }

    private void saveExerciseItemsFromSharedState(StudySessionEntity studySessionEntity,
                                                  ResourceBundleEntity resourceBundleEntity,
                                                  List<StructuredExerciseItemResponse> exerciseItems) {
        List<ExerciseItemEntity> entities = new ArrayList<>();
        for (StructuredExerciseItemResponse item : exerciseItems) {
            item.setSessionId(studySessionEntity.getId());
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
            entities.add(entity);
        }
        exerciseItemService.saveBatch(entities);
    }

    private String buildStageEventMessage(AgentExecutionResult executionResult) {
        return switch (LearningSessionFlowStageEnum.valueOf(executionResult.getTargetStage())) {
            case DIAGNOSING -> "学习会话已推进到诊断中";
            case DIAGNOSED -> "结构化诊断结果已进入协调器";
            case PLANNING -> "学习会话已推进到规划中";
            case PLANNED -> "结构化学习规划已生成";
            case DISCUSSING -> "学习会话已推进到讨论中";
            case DISCUSSED -> "结构化深度讨论记录已生成";
            case PRACTICING -> "资源包已审核，练习题已生成，等待提交练习答案";
            case COMPLETED -> "反思报告已生成，学习会话已完成";
            case CREATED -> "学习会话创建完成";
        };
    }

    private StudentEntity resolveStudent(LearningSessionCreateRequest request) {
        if (request.getStudentId() != null) {
            StudentEntity studentEntity = studentService.getById(request.getStudentId());
            if (studentEntity != null) {
                return studentEntity;
            }
        }

        StudentEntity defaultStudentEntity = studentService.getOne(QueryWrapper.create()
                .from(StudentEntity.class)
                .where("student_no = ?", DEFAULT_STUDENT_NO));
        if (defaultStudentEntity != null) {
            return defaultStudentEntity;
        }

        StudentEntity studentEntity = new StudentEntity();
        studentEntity.setStudentNo(DEFAULT_STUDENT_NO);
        studentEntity.setStudentName("默认体验学生");
        studentEntity.setGradeLevel("HIGH_SCHOOL");
        studentEntity.setPhysicsLevel(PhysicsLevelEnum.MEDIUM.name());
        studentEntity.setAccountStatus(AccountStatusEnum.ACTIVE.name());
        studentService.save(studentEntity);
        return studentEntity;
    }

    private void updateSessionStage(StudySessionEntity studySessionEntity,
                                    LearningSessionFlowStageEnum stageEnum,
                                    String latestSummary) {
        studySessionEntity.setCurrentStage(stageEnum.name());
        studySessionEntity.setLatestSummary(latestSummary);
        studySessionEntity.setSessionStatus(resolveSessionStatus(stageEnum));
        if (stageEnum == LearningSessionFlowStageEnum.COMPLETED) {
            studySessionEntity.setFinishedTime(LocalDateTime.now());
        }
        studySessionService.updateById(studySessionEntity);
    }

    private String resolveSessionStatus(LearningSessionFlowStageEnum stageEnum) {
        return switch (stageEnum) {
            case CREATED -> StudySessionStatusEnum.PENDING.name();
            case COMPLETED -> StudySessionStatusEnum.COMPLETED.name();
            default -> StudySessionStatusEnum.IN_PROGRESS.name();
        };
    }

    private StudySessionEntity requireStudySession(Long studySessionId) {
        StudySessionEntity studySessionEntity = studySessionService.getById(studySessionId);
        if (studySessionEntity == null) {
            throw new IllegalArgumentException("学习会话不存在，studySessionId=" + studySessionId);
        }
        return studySessionEntity;
    }

    private DiagnosisReportEntity loadDiagnosisReport(Long studySessionId) {
        return diagnosisReportService.getOne(QueryWrapper.create()
                .from(DiagnosisReportEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private LearningPlanEntity loadLearningPlan(Long studySessionId) {
        return learningPlanService.getOne(QueryWrapper.create()
                .from(LearningPlanEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private List<DiscussionTurnEntity> loadDiscussionTurns(Long studySessionId) {
        return discussionTurnService.list(QueryWrapper.create()
                .from(DiscussionTurnEntity.class)
                .where("study_session_id = ?", studySessionId)
                .orderBy("turn_no", true));
    }

    private ResourceBundleEntity loadResourceBundle(Long studySessionId) {
        return resourceBundleService.getOne(QueryWrapper.create()
                .from(ResourceBundleEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private List<ExerciseItemEntity> loadExerciseItems(Long resourceBundleId) {
        return exerciseItemService.list(QueryWrapper.create()
                .from(ExerciseItemEntity.class)
                .where("resource_bundle_id = ?", resourceBundleId)
                .orderBy("id", true));
    }

    private String generateSessionNo() {
        return "SS" + LocalDateTime.now().format(SESSION_NO_TIME_FORMATTER)
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    private String resolveTargetSummary(LearningSessionCreateRequest request) {
        if (request.getTargetSummary() != null && !request.getTargetSummary().isBlank()) {
            return request.getTargetSummary();
        }
        return "完成力学基础诊断并推进到深度讨论阶段";
    }

    private StudySessionCacheState loadOrBuildCacheState(StudySessionEntity studySessionEntity) {
        String cacheKey = buildSessionCacheKey(studySessionEntity.getId());
        Map<Object, Object> cacheMap = stringRedisTemplate.opsForHash().entries(cacheKey);
        if (!cacheMap.isEmpty()) {
            return mapToCacheState(cacheMap);
        }
        StudySessionCacheState cacheState = buildCacheState(
                studySessionEntity,
                LearningSessionFlowStageEnum.valueOf(studySessionEntity.getCurrentStage()),
                loadDiscussionTurns(studySessionEntity.getId()).size(),
                !LearningSessionFlowStageEnum.COMPLETED.name().equals(studySessionEntity.getCurrentStage()),
                resolveNextStage(studySessionEntity.getCurrentStage()),
                studySessionEntity.getLatestSummary(),
                DEFAULT_TARGET_KNOWLEDGE_POINT_ID,
                1
        );
        writeSessionCache(cacheState);
        return cacheState;
    }

    private StudySessionCacheState buildCacheState(StudySessionEntity studySessionEntity,
                                                   LearningSessionFlowStageEnum currentStage,
                                                   Integer currentTurnNo,
                                                   Boolean canAdvance,
                                                   String nextStage,
                                                   String latestSummary,
                                                   Long targetKnowledgePointId,
                                                   Integer cacheVersion) {
        StudySessionCacheState cacheState = new StudySessionCacheState();
        cacheState.setStudySessionId(studySessionEntity.getId());
        cacheState.setSessionNo(studySessionEntity.getSessionNo());
        cacheState.setStudentId(studySessionEntity.getStudentId());
        cacheState.setCurrentStage(currentStage.name());
        cacheState.setSessionStatus(studySessionEntity.getSessionStatus());
        cacheState.setCurrentTurnNo(currentTurnNo);
        cacheState.setCanAdvance(canAdvance);
        cacheState.setNextStage(nextStage);
        cacheState.setLatestSummary(latestSummary);
        cacheState.setLastActiveTime(LocalDateTime.now());
        cacheState.setTargetKnowledgePointId(targetKnowledgePointId);
        cacheState.setCacheVersion(cacheVersion);
        return cacheState;
    }

    private void writeSessionCache(StudySessionCacheState cacheState) {
        String cacheKey = buildSessionCacheKey(cacheState.getStudySessionId());
        Map<String, String> cacheValueMap = new LinkedHashMap<>();
        cacheValueMap.put("studySessionId", String.valueOf(cacheState.getStudySessionId()));
        cacheValueMap.put("sessionNo", cacheState.getSessionNo());
        cacheValueMap.put("studentId", String.valueOf(cacheState.getStudentId()));
        cacheValueMap.put("currentStage", cacheState.getCurrentStage());
        cacheValueMap.put("sessionStatus", cacheState.getSessionStatus());
        cacheValueMap.put("currentTurnNo", String.valueOf(cacheState.getCurrentTurnNo()));
        cacheValueMap.put("canAdvance", String.valueOf(cacheState.getCanAdvance()));
        cacheValueMap.put("nextStage", cacheState.getNextStage() == null ? "" : cacheState.getNextStage());
        cacheValueMap.put("latestSummary", cacheState.getLatestSummary() == null ? "" : cacheState.getLatestSummary());
        cacheValueMap.put("lastActiveTime", cacheState.getLastActiveTime().toString());
        cacheValueMap.put("targetKnowledgePointId", String.valueOf(cacheState.getTargetKnowledgePointId()));
        cacheValueMap.put("cacheVersion", String.valueOf(cacheState.getCacheVersion()));
        stringRedisTemplate.opsForHash().putAll(cacheKey, cacheValueMap);
    }

    private void writeLearningPlanSharedCache(StudySessionEntity studySessionEntity,
                                              String learningPlanContent) {
        StructuredLearningPlanResponse learningPlan = readLearningPlan(learningPlanContent);
        if (learningPlan == null) {
            return;
        }

        String stateKey = buildSessionCacheKey(studySessionEntity.getId());
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("learningPlanReady", "true");
        stateValueMap.put("learningPlanPathType", learningPlan.getPathType());
        stateValueMap.put("learningPlanNeedDiscussion", String.valueOf(learningPlan.getNeedDiscussion()));
        stateValueMap.put("learningPlanEstimatedMinutes", String.valueOf(learningPlan.getEstimatedMinutes()));
        stateValueMap.put("learningPlanDiscussionFocus", String.join(",", learningPlan.getDiscussionFocus()));
        keepExistingFallbackStages(stateKey, stateValueMap);
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("targetKnowledgePointId", String.valueOf(learningPlan.getTargetKnowledgePointId()));
        sharedValueMap.put("currentStage", studySessionEntity.getCurrentStage());
        sharedValueMap.put("learningPlan", learningPlanContent);
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void writeDiscussionSharedCache(StudySessionEntity studySessionEntity,
                                            LearningSessionSharedState sharedState) {
        List<String> discussionMessages = new ArrayList<>();
        for (com.zhixueban.socrates.session.agent.model.dto.DiscussionRoundState roundState : sharedState.getDiscussionRounds()) {
            for (com.zhixueban.socrates.session.agent.model.dto.DiscussionMessageRecord messageRecord : roundState.getMessageRecords()) {
                discussionMessages.add(messageRecord.getContent());
            }
        }
        String stateKey = buildSessionCacheKey(studySessionEntity.getId());
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("discussionReady", "true");
        stateValueMap.put("discussionMessageCount", String.valueOf(discussionMessages.size()));
        stateValueMap.put("discussionFocus", sharedState.getDiscussionRounds().isEmpty()
                ? ""
                : sharedState.getDiscussionRounds().get(0).getRoundTopic());
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        keepExistingFallbackStages(stateKey, stateValueMap);
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("discussion", "[" + String.join(",", discussionMessages) + "]");
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void writeResourceSharedCache(StudySessionEntity studySessionEntity,
                                          StructuredResourceBundleResponse resourceBundle) {
        String stateKey = buildSessionCacheKey(studySessionEntity.getId());
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("resourceReady", "true");
        stateValueMap.put("resourceReviewStatus", resourceBundle.getReviewStatus());
        stateValueMap.put("resourceRetryCount", String.valueOf(resourceBundle.getRetryCount()));
        stateValueMap.put("resourceType", resourceBundle.getResourceType());
        stateValueMap.put("resourceDifficultyLevel", resourceBundle.getDifficultyLevel());
        stateValueMap.put("resourceTitle", resourceBundle.getTitle());
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        keepExistingFallbackStages(stateKey, stateValueMap);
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

    private void writeExerciseSharedCache(StudySessionEntity studySessionEntity,
                                          List<StructuredExerciseItemResponse> exerciseItems) {
        String stateKey = buildSessionCacheKey(studySessionEntity.getId());
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("exerciseReady", "true");
        stateValueMap.put("exerciseItemCount", String.valueOf(exerciseItems.size()));
        stateValueMap.put("practiceStatus", "WAITING_ANSWER");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        keepExistingFallbackStages(stateKey, stateValueMap);
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("exerciseItems", writeExerciseItems(exerciseItems));
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void pushDiscussionEvents(StudySessionEntity studySessionEntity,
                                      List<DiscussionTurnEntity> discussionTurns) {
        for (DiscussionTurnEntity discussionTurn : discussionTurns) {
            LearningSessionStageEventResponse eventResponse = new LearningSessionStageEventResponse();
            eventResponse.setStudySessionId(studySessionEntity.getId());
            eventResponse.setSessionNo(studySessionEntity.getSessionNo());
            eventResponse.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSED.name());
            eventResponse.setSessionStatus(studySessionEntity.getSessionStatus());
            eventResponse.setMessage("讨论消息已生成：" + discussionTurn.getTurnSummary());
            eventResponse.setEventTime(LocalDateTime.now());
            try {
                sseEmitterManager.send(studySessionEntity.getSessionNo(), "discussion-turn-generated", eventResponse);
                sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), "discussion-turn-generated", eventResponse);
            } catch (IOException exception) {
                throw new IllegalStateException("讨论 SSE 事件推送失败", exception);
            }
        }
    }

    private void pushResourceEvents(StudySessionEntity studySessionEntity,
                                    StructuredResourceBundleResponse resourceBundle) {
        pushResourceEvent(studySessionEntity, "resource-generated", "资源包已生成：" + resourceBundle.getTitle());
        pushResourceEvent(studySessionEntity, "resource-reviewed", "资源包审核结果：" + resourceBundle.getReviewStatus());
    }

    private void pushLearningPlanEvent(StudySessionEntity studySessionEntity,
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
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("学习规划 SSE 事件推送失败", exception);
        }
    }

    private void pushResourceEvent(StudySessionEntity studySessionEntity,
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
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("资源 SSE 事件推送失败", exception);
        }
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
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("练习 SSE 事件推送失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String learningPlanContent) {
        try {
            return objectMapper.readValue(learningPlanContent, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private StudySessionCacheState mapToCacheState(Map<Object, Object> cacheMap) {
        StudySessionCacheState cacheState = new StudySessionCacheState();
        cacheState.setStudySessionId(Long.valueOf(String.valueOf(cacheMap.get("studySessionId"))));
        cacheState.setSessionNo(String.valueOf(cacheMap.get("sessionNo")));
        cacheState.setStudentId(Long.valueOf(String.valueOf(cacheMap.get("studentId"))));
        cacheState.setCurrentStage(String.valueOf(cacheMap.get("currentStage")));
        cacheState.setSessionStatus(String.valueOf(cacheMap.get("sessionStatus")));
        cacheState.setCurrentTurnNo(Integer.valueOf(String.valueOf(cacheMap.get("currentTurnNo"))));
        cacheState.setCanAdvance(Boolean.valueOf(String.valueOf(cacheMap.get("canAdvance"))));
        String nextStage = String.valueOf(cacheMap.get("nextStage"));
        cacheState.setNextStage(nextStage.isBlank() ? null : nextStage);
        cacheState.setLatestSummary(String.valueOf(cacheMap.get("latestSummary")));
        cacheState.setLastActiveTime(LocalDateTime.parse(String.valueOf(cacheMap.get("lastActiveTime"))));
        cacheState.setTargetKnowledgePointId(resolveTargetKnowledgePointId(cacheMap));
        cacheState.setCacheVersion(resolveCacheVersion(cacheMap));
        return cacheState;
    }

    private Long resolveTargetKnowledgePointId(StudySessionCacheState cacheState) {
        return cacheState.getTargetKnowledgePointId() == null
                ? DEFAULT_TARGET_KNOWLEDGE_POINT_ID
                : cacheState.getTargetKnowledgePointId();
    }

    private Long resolveTargetKnowledgePointId(Map<Object, Object> cacheMap) {
        Object value = cacheMap.get("targetKnowledgePointId");
        return value == null || String.valueOf(value).isBlank()
                ? DEFAULT_TARGET_KNOWLEDGE_POINT_ID
                : Long.valueOf(String.valueOf(value));
    }

    private Integer resolveCacheVersion(Map<Object, Object> cacheMap) {
        Object value = cacheMap.get("cacheVersion");
        return value == null || String.valueOf(value).isBlank()
                ? 1
                : Integer.valueOf(String.valueOf(value));
    }

    private void keepExistingFallbackStages(String stateKey,
                                            Map<String, String> stateValueMap) {
        Object existingFallbackStages = stringRedisTemplate.opsForHash().get(stateKey, "fallbackStages");
        if (existingFallbackStages != null && !String.valueOf(existingFallbackStages).isBlank()) {
            stateValueMap.put("fallbackStages", String.valueOf(existingFallbackStages));
        }
    }

    private Map<Object, Object> loadSessionStateMap(Long studySessionId) {
        return stringRedisTemplate.opsForHash().entries(buildSessionCacheKey(studySessionId));
    }

    private ProviderSummaryResponse toProviderSummary(Map<Object, Object> sessionStateMap) {
        ProviderSummaryResponse response = new ProviderSummaryResponse();
        response.setAiEnabled(aiProperties.isEnabled());
        response.setCurrentProvider(resolveCurrentProvider(sessionStateMap));
        response.setDiagnosisProvider("RULE_BASED");
        response.setLearningPlanProvider(readProviderValue(sessionStateMap, "learningPlanProvider"));
        response.setDiscussionProvider(readProviderValue(sessionStateMap, "discussionProvider"));
        response.setResourceProvider(readProviderValue(sessionStateMap, "resourceProvider"));
        response.setResourceReviewProvider(readProviderValue(sessionStateMap, "resourceReviewProvider"));
        response.setExerciseProvider(readProviderValue(sessionStateMap, "exerciseProvider"));
        response.setReflectionProvider(readProviderValue(sessionStateMap, "reflectionProvider"));
        response.setFallbackFlags(toFallbackFlags(sessionStateMap));
        response.setFallbackReasons(toFallbackReasons(sessionStateMap));
        return response;
    }

    private Map<String, Boolean> toFallbackFlags(Map<Object, Object> sessionStateMap) {
        Map<String, Boolean> fallbackFlags = new LinkedHashMap<>();
        fallbackFlags.put("learningPlan", readBooleanStateValue(sessionStateMap, "learningPlanProviderFallback"));
        fallbackFlags.put("discussion", readBooleanStateValue(sessionStateMap, "discussionProviderFallback"));
        fallbackFlags.put("resource", readBooleanStateValue(sessionStateMap, "resourceProviderFallback"));
        fallbackFlags.put("resourceReview", readBooleanStateValue(sessionStateMap, "resourceReviewProviderFallback"));
        fallbackFlags.put("exercise", readBooleanStateValue(sessionStateMap, "exerciseProviderFallback"));
        fallbackFlags.put("reflection", readBooleanStateValue(sessionStateMap, "reflectionProviderFallback"));
        return fallbackFlags;
    }

    private Map<String, String> toFallbackReasons(Map<Object, Object> sessionStateMap) {
        Map<String, String> fallbackReasons = new LinkedHashMap<>();
        putIfNotBlank(fallbackReasons, "learningPlan", readStateValue(sessionStateMap, "learningPlanProviderFallbackReason"));
        putIfNotBlank(fallbackReasons, "discussion", readStateValue(sessionStateMap, "discussionProviderFallbackReason"));
        putIfNotBlank(fallbackReasons, "resource", readStateValue(sessionStateMap, "resourceProviderFallbackReason"));
        putIfNotBlank(fallbackReasons, "resourceReview", readStateValue(sessionStateMap, "resourceReviewProviderFallbackReason"));
        putIfNotBlank(fallbackReasons, "exercise", readStateValue(sessionStateMap, "exerciseProviderFallbackReason"));
        putIfNotBlank(fallbackReasons, "reflection", readStateValue(sessionStateMap, "reflectionProviderFallbackReason"));
        return fallbackReasons;
    }

    private DeterministicFactsResponse toDeterministicFacts() {
        DeterministicFactsResponse response = new DeterministicFactsResponse();
        response.setDiagnosisProvider("RULE_BASED");
        response.setJudgeMode("DETERMINISTIC");
        response.setMasteryMode("DETERMINISTIC");
        return response;
    }

    private String resolveCurrentProvider(Map<Object, Object> sessionStateMap) {
        List<String> providerValues = List.of(
                readStateValue(sessionStateMap, "learningPlanProvider"),
                readStateValue(sessionStateMap, "discussionProvider"),
                readStateValue(sessionStateMap, "resourceProvider"),
                readStateValue(sessionStateMap, "resourceReviewProvider"),
                readStateValue(sessionStateMap, "exerciseProvider"),
                readStateValue(sessionStateMap, "reflectionProvider")
        );
        for (String providerValue : providerValues) {
            if (providerValue != null && providerValue.startsWith("AI:")) {
                String providerPart = providerValue.substring("AI:".length());
                int modelSeparatorIndex = providerPart.indexOf('/');
                return modelSeparatorIndex < 0 ? providerPart : providerPart.substring(0, modelSeparatorIndex);
            }
        }
        return aiProperties.isEnabled() ? aiProperties.getProvider() : "none";
    }

    private String readProviderValue(Map<Object, Object> sessionStateMap,
                                     String key) {
        String value = readStateValue(sessionStateMap, key);
        return value == null || value.isBlank() ? "未执行" : value;
    }

    private String readStateValue(Map<Object, Object> sessionStateMap,
                                  String key) {
        Object value = sessionStateMap.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private Boolean readBooleanStateValue(Map<Object, Object> sessionStateMap,
                                          String key) {
        return Boolean.valueOf(readStateValue(sessionStateMap, key));
    }

    private List<String> parseCsvValues(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (String item : value.split(",")) {
            if (!item.isBlank()) {
                values.add(item.trim());
            }
        }
        return values;
    }

    private void putIfNotBlank(Map<String, String> valueMap,
                               String key,
                               String value) {
        if (value != null && !value.isBlank()) {
            valueMap.put(key, value);
        }
    }

    private String buildSessionCacheKey(Long studySessionId) {
        return RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionId;
    }

    private String resolveNextStage(String currentStage) {
        return switch (LearningSessionFlowStageEnum.valueOf(currentStage)) {
            case CREATED -> LearningSessionFlowStageEnum.DIAGNOSING.name();
            case DIAGNOSING -> LearningSessionFlowStageEnum.DIAGNOSED.name();
            case DIAGNOSED -> LearningSessionFlowStageEnum.PLANNING.name();
            case PLANNING -> LearningSessionFlowStageEnum.PLANNED.name();
            case PLANNED -> LearningSessionFlowStageEnum.DISCUSSING.name();
            case DISCUSSING -> LearningSessionFlowStageEnum.DISCUSSED.name();
            case DISCUSSED -> LearningSessionFlowStageEnum.PRACTICING.name();
            case PRACTICING -> LearningSessionFlowStageEnum.COMPLETED.name();
            case COMPLETED -> null;
        };
    }

    private LearningSessionOperateResponse buildOperateResponse(StudySessionEntity studySessionEntity,
                                                                StudySessionCacheState cacheState,
                                                                String message) {
        LearningSessionOperateResponse response = new LearningSessionOperateResponse();
        response.setStudySessionId(studySessionEntity.getId());
        response.setSessionNo(studySessionEntity.getSessionNo());
        response.setState(toStateResponse(cacheState));
        response.setMessage(message);
        return response;
    }

    private LearningSessionStateResponse toStateResponse(StudySessionCacheState cacheState) {
        LearningSessionStateResponse stateResponse = new LearningSessionStateResponse();
        stateResponse.setCurrentStage(cacheState.getCurrentStage());
        stateResponse.setSessionStatus(cacheState.getSessionStatus());
        stateResponse.setCurrentTurnNo(cacheState.getCurrentTurnNo());
        stateResponse.setCanAdvance(cacheState.getCanAdvance());
        stateResponse.setNextStage(cacheState.getNextStage());
        stateResponse.setLatestSummary(cacheState.getLatestSummary());
        stateResponse.setLastActiveTime(cacheState.getLastActiveTime());
        return stateResponse;
    }

    private DiagnosisReportSummaryResponse toDiagnosisSummary(DiagnosisReportEntity diagnosisReportEntity) {
        if (diagnosisReportEntity == null) {
            return null;
        }
        DiagnosisReportSummaryResponse response = new DiagnosisReportSummaryResponse();
        response.setDiagnosisReportId(diagnosisReportEntity.getId());
        response.setDiagnosisStatus(diagnosisReportEntity.getDiagnosisStatus());
        response.setMisunderstandingSummary(diagnosisReportEntity.getMisunderstandingSummary());
        response.setReportContent(diagnosisReportEntity.getReportContent());
        return response;
    }

    private LearningPlanSummaryResponse toLearningPlanSummary(LearningPlanEntity learningPlanEntity) {
        if (learningPlanEntity == null) {
            return null;
        }
        LearningPlanSummaryResponse response = new LearningPlanSummaryResponse();
        response.setLearningPlanId(learningPlanEntity.getId());
        response.setPlanStatus(learningPlanEntity.getPlanStatus());
        response.setPlanTitle(learningPlanEntity.getPlanTitle());
        response.setPlanGoal(learningPlanEntity.getPlanGoal());
        response.setRecommendedSteps(learningPlanEntity.getRecommendedSteps());
        StructuredLearningPlanResponse structuredLearningPlan = readLearningPlan(learningPlanEntity.getRecommendedSteps());
        if (structuredLearningPlan != null) {
            response.setPathType(structuredLearningPlan.getPathType());
            response.setPrerequisiteRepairItems(structuredLearningPlan.getPrerequisiteRepairItems());
            response.setDiscussionFocus(structuredLearningPlan.getDiscussionFocus());
            response.setResourceRequirements(structuredLearningPlan.getResourceRequirements());
            response.setExercisePlan(structuredLearningPlan.getExercisePlan());
            response.setNeedDiscussion(structuredLearningPlan.getNeedDiscussion());
            response.setEstimatedMinutes(structuredLearningPlan.getEstimatedMinutes());
        }
        return response;
    }

    private List<DiscussionTurnResponse> toDiscussionTurnResponses(List<DiscussionTurnEntity> discussionTurnEntities) {
        List<DiscussionTurnResponse> responses = new ArrayList<>();
        for (DiscussionTurnEntity entity : discussionTurnEntities) {
            DiscussionTurnResponse response = new DiscussionTurnResponse();
            response.setDiscussionTurnId(entity.getId());
            response.setTurnNo(entity.getTurnNo());
            response.setSpeakerRole(entity.getSpeakerRole());
            response.setStageCode(entity.getStageCode());
            response.setQuestionText(entity.getQuestionText());
            response.setAnswerText(entity.getAnswerText());
            response.setTurnSummary(entity.getTurnSummary());
            StructuredDiscussionMessageResponse structuredMessage = readDiscussionMessage(entity.getAnswerText());
            if (structuredMessage != null) {
                response.setDiscussionFocus(structuredMessage.getDiscussionFocus());
                response.setSpeakerAgent(structuredMessage.getSpeakerAgent());
                response.setMessageType(structuredMessage.getMessageType());
                response.setEvidence(structuredMessage.getEvidence());
                response.setMisconceptionTarget(structuredMessage.getMisconceptionTarget());
                response.setSynthesisConclusion(structuredMessage.getSynthesisConclusion());
                response.setNextAction(structuredMessage.getNextAction());
                response.setCreatedAt(structuredMessage.getCreatedAt());
            }
            responses.add(response);
        }
        return responses;
    }

    private StructuredDiscussionMessageResponse readDiscussionMessage(String messageContent) {
        try {
            return objectMapper.readValue(messageContent, StructuredDiscussionMessageResponse.class);
        } catch (Exception exception) {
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

    private String writeExerciseItem(StructuredExerciseItemResponse exerciseItem) {
        try {
            return objectMapper.writeValueAsString(exerciseItem);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化练习题序列化失败", exception);
        }
    }

    private String writeExerciseItems(List<StructuredExerciseItemResponse> exerciseItems) {
        try {
            return objectMapper.writeValueAsString(exerciseItems);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化练习题列表序列化失败", exception);
        }
    }

    private LearningSessionAgentPlaceholderResponse buildAgentPlaceholder(StudySessionCacheState cacheState) {
        LearningSessionAgentPlaceholderResponse response = new LearningSessionAgentPlaceholderResponse();
        response.setCurrentStage(cacheState.getCurrentStage());
        response.setExpectedAction(cacheState.getCanAdvance()
                ? "当前已由协调器驱动占位 Agent，可继续替换为真实 Agent 执行"
                : "当前最小主流程已完成，等待后续能力扩展");
        return response;
    }

    private void pushStageEvent(StudySessionEntity studySessionEntity,
                                StudySessionCacheState cacheState,
                                String message) {
        LearningSessionStageEventResponse eventResponse = new LearningSessionStageEventResponse();
        eventResponse.setStudySessionId(studySessionEntity.getId());
        eventResponse.setSessionNo(studySessionEntity.getSessionNo());
        eventResponse.setCurrentStage(cacheState.getCurrentStage());
        eventResponse.setSessionStatus(cacheState.getSessionStatus());
        eventResponse.setMessage(message);
        eventResponse.setEventTime(LocalDateTime.now());
        try {
            sseEmitterManager.send(studySessionEntity.getSessionNo(), "session-stage-changed", eventResponse);
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), "session-stage-changed", eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("SSE 事件推送失败", exception);
        }
    }
}
