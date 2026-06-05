package com.zhixueban.socrates.session.learningplan.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.LearningPlanStatusEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.LearningPlanProvider;
import com.zhixueban.socrates.session.learningplan.service.LearningPlanFlowService;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.service.DiagnosisReportService;
import com.zhixueban.socrates.service.LearningPlanService;
import com.zhixueban.socrates.service.StudySessionService;
import com.zhixueban.socrates.sse.SseEmitterManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 学习规划流程服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class LearningPlanFlowServiceImpl implements LearningPlanFlowService {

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
     * 学习规划 Provider。
     */
    private final LearningPlanProvider learningPlanProvider;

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

    public LearningPlanFlowServiceImpl(StudySessionService studySessionService,
                                       DiagnosisReportService diagnosisReportService,
                                       LearningPlanService learningPlanService,
                                       LearningPlanProvider learningPlanProvider,
                                       StringRedisTemplate stringRedisTemplate,
                                       SseEmitterManager sseEmitterManager,
                                       ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.diagnosisReportService = diagnosisReportService;
        this.learningPlanService = learningPlanService;
        this.learningPlanProvider = learningPlanProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    @Override
    public StructuredLearningPlanResponse getPlan(Long studySessionId) {
        requireStudySession(studySessionId);
        LearningPlanEntity learningPlanEntity = loadLearningPlan(studySessionId);
        if (learningPlanEntity == null) {
            return null;
        }
        return readLearningPlan(learningPlanEntity.getRecommendedSteps());
    }

    /**
     * 根据诊断结果重新生成学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructuredLearningPlanResponse regeneratePlan(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        DiagnosisReportEntity diagnosisReportEntity = requireDiagnosisReport(studySessionId);
        StructuredDiagnosisResultResponse diagnosisResult = readDiagnosisResult(diagnosisReportEntity.getReportContent());
        StructuredLearningPlanResponse learningPlan = learningPlanProvider.generate(diagnosisResult);
        saveLearningPlan(studySessionEntity, diagnosisReportEntity, learningPlan);
        writeLearningPlanCache(studySessionEntity, learningPlan);
        pushLearningPlanEvent(studySessionEntity, "learning-plan-generated", "学习规划已根据诊断结果生成");
        return learningPlan;
    }

    private void saveLearningPlan(StudySessionEntity studySessionEntity,
                                  DiagnosisReportEntity diagnosisReportEntity,
                                  StructuredLearningPlanResponse learningPlan) {
        LearningPlanEntity learningPlanEntity = loadLearningPlan(studySessionEntity.getId());
        boolean newPlan = learningPlanEntity == null;
        if (newPlan) {
            learningPlanEntity = new LearningPlanEntity();
            learningPlanEntity.setStudySessionId(studySessionEntity.getId());
        }
        learningPlanEntity.setDiagnosisReportId(diagnosisReportEntity.getId());
        learningPlanEntity.setPlanStatus(LearningPlanStatusEnum.GENERATED.name());
        learningPlanEntity.setPlanTitle(resolvePlanTitle(learningPlan));
        learningPlanEntity.setPlanGoal(learningPlan.getSessionGoal());
        learningPlanEntity.setRecommendedSteps(writeLearningPlan(learningPlan));
        learningPlanEntity.setFocusKnowledgeCodes(join(learningPlan.getDiscussionFocus()));
        if (newPlan) {
            learningPlanService.save(learningPlanEntity);
        } else {
            learningPlanService.updateById(learningPlanEntity);
        }

        studySessionEntity.setLatestSummary("结构化学习规划已生成，可继续推进到已规划阶段");
        studySessionService.updateById(studySessionEntity);
    }

    private void writeLearningPlanCache(StudySessionEntity studySessionEntity,
                                        StructuredLearningPlanResponse learningPlan) {
        String stateKey = RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("learningPlanReady", "true");
        stateValueMap.put("learningPlanPathType", learningPlan.getPathType());
        stateValueMap.put("learningPlanNeedDiscussion", String.valueOf(learningPlan.getNeedDiscussion()));
        stateValueMap.put("learningPlanEstimatedMinutes", String.valueOf(learningPlan.getEstimatedMinutes()));
        stateValueMap.put("learningPlanDiscussionFocus", join(learningPlan.getDiscussionFocus()));
        stateValueMap.put("canAdvance", "true");
        stateValueMap.put("nextStage", LearningSessionFlowStageEnum.PLANNED.name());
        stateValueMap.put("latestSummary", "结构化学习规划已生成，可继续推进到已规划阶段");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("targetKnowledgePointId", String.valueOf(learningPlan.getTargetKnowledgePointId()));
        sharedValueMap.put("currentStage", studySessionEntity.getCurrentStage());
        sharedValueMap.put("learningPlan", writeLearningPlan(learningPlan));
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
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
            sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), eventName, eventResponse);
            sseEmitterManager.send(studySessionEntity.getSessionNo(), eventName, eventResponse);
        } catch (IOException exception) {
            throw new IllegalStateException("学习规划 SSE 事件推送失败", exception);
        }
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
            throw new IllegalStateException("学习规划依赖诊断结果，请先完成诊断");
        }
        return diagnosisReportEntity;
    }

    private LearningPlanEntity loadLearningPlan(Long studySessionId) {
        return learningPlanService.getOne(QueryWrapper.create()
                .from(LearningPlanEntity.class)
                .where("study_session_id = ?", studySessionId));
    }

    private String resolvePlanTitle(StructuredLearningPlanResponse learningPlan) {
        return switch (learningPlan.getPathType()) {
            case "PREREQUISITE_REPAIR" -> "牛顿第二定律前序补弱规划";
            case "MISCONCEPTION_DISCUSSION" -> "牛顿第二定律误区讨论规划";
            default -> "牛顿第二定律进阶巩固规划";
        };
    }

    private String join(Iterable<String> values) {
        StringJoiner stringJoiner = new StringJoiner(",");
        if (values == null) {
            return "";
        }
        for (String value : values) {
            stringJoiner.add(value);
        }
        return stringJoiner.toString();
    }

    private StructuredDiagnosisResultResponse readDiagnosisResult(String reportContent) {
        try {
            return objectMapper.readValue(reportContent, StructuredDiagnosisResultResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("学习规划读取结构化诊断结果失败", exception);
        }
    }

    private String writeLearningPlan(StructuredLearningPlanResponse learningPlan) {
        try {
            return objectMapper.writeValueAsString(learningPlan);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化学习规划序列化失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String planContent) {
        try {
            return objectMapper.readValue(planContent, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }
}
