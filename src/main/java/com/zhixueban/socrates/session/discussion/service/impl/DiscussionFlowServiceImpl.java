package com.zhixueban.socrates.session.discussion.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.zhixueban.socrates.ai.AiProviderExecutionContext;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.DiscussionRoleEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.DiscussionProvider;
import com.zhixueban.socrates.session.discussion.service.DiscussionFlowService;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.service.DiagnosisReportService;
import com.zhixueban.socrates.service.DiscussionTurnService;
import com.zhixueban.socrates.service.LearningPlanService;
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

/**
 * 深度讨论流程服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class DiscussionFlowServiceImpl implements DiscussionFlowService {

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
     * 深度讨论 Provider。
     */
    private final DiscussionProvider discussionProvider;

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

    public DiscussionFlowServiceImpl(StudySessionService studySessionService,
                                     DiagnosisReportService diagnosisReportService,
                                     LearningPlanService learningPlanService,
                                     DiscussionTurnService discussionTurnService,
                                     DiscussionProvider discussionProvider,
                                     StringRedisTemplate stringRedisTemplate,
                                     SseEmitterManager sseEmitterManager,
                                     ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.diagnosisReportService = diagnosisReportService;
        this.learningPlanService = learningPlanService;
        this.discussionTurnService = discussionTurnService;
        this.discussionProvider = discussionProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    /**
     * 查询讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    @Override
    public StructuredDiscussionResultResponse getDiscussion(Long studySessionId) {
        requireStudySession(studySessionId);
        List<DiscussionTurnEntity> discussionTurns = loadDiscussionTurns(studySessionId);
        if (discussionTurns.isEmpty()) {
            return null;
        }
        return toDiscussionResult(discussionTurns);
    }

    /**
     * 根据学习规划重新生成讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructuredDiscussionResultResponse regenerateDiscussion(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        DiagnosisReportEntity diagnosisReportEntity = requireDiagnosisReport(studySessionId);
        LearningPlanEntity learningPlanEntity = requireLearningPlan(studySessionId);
        StructuredDiagnosisResultResponse diagnosisResult = readDiagnosisResult(diagnosisReportEntity.getReportContent());
        StructuredLearningPlanResponse learningPlan = readLearningPlan(learningPlanEntity.getRecommendedSteps());
        StructuredDiscussionResultResponse discussionResult = discussionProvider.generate(learningPlan, diagnosisResult);
        replaceDiscussionTurns(studySessionEntity, learningPlanEntity, discussionResult);
        writeDiscussionCache(studySessionEntity, discussionResult);
        pushDiscussionEvents(studySessionEntity, discussionResult);
        return discussionResult;
    }

    private void replaceDiscussionTurns(StudySessionEntity studySessionEntity,
                                        LearningPlanEntity learningPlanEntity,
                                        StructuredDiscussionResultResponse discussionResult) {
        List<DiscussionTurnEntity> oldTurns = loadDiscussionTurns(studySessionEntity.getId());
        if (!oldTurns.isEmpty()) {
            discussionTurnService.removeByIds(oldTurns.stream().map(DiscussionTurnEntity::getId).toList());
        }
        discussionTurnService.saveBatch(toDiscussionTurnEntities(studySessionEntity, learningPlanEntity, discussionResult));
    }

    private List<DiscussionTurnEntity> toDiscussionTurnEntities(StudySessionEntity studySessionEntity,
                                                                LearningPlanEntity learningPlanEntity,
                                                                StructuredDiscussionResultResponse discussionResult) {
        List<DiscussionTurnEntity> entities = new ArrayList<>();
        int turnNo = 1;
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            DiscussionTurnEntity entity = new DiscussionTurnEntity();
            entity.setStudySessionId(studySessionEntity.getId());
            entity.setLearningPlanId(learningPlanEntity.getId());
            entity.setTurnNo(turnNo++);
            entity.setSpeakerRole(resolveSpeakerRole(message));
            entity.setStageCode(LearningSessionFlowStageEnum.DISCUSSING.name());
            entity.setQuestionText(message.getDiscussionFocus());
            entity.setAnswerText(writeDiscussionMessage(message));
            entity.setTurnSummary(message.getArgumentTitle());
            entities.add(entity);
        }
        return entities;
    }

    private StructuredDiscussionResultResponse toDiscussionResult(List<DiscussionTurnEntity> discussionTurns) {
        StructuredDiscussionResultResponse result = new StructuredDiscussionResultResponse();
        List<StructuredDiscussionMessageResponse> messages = new ArrayList<>();
        for (DiscussionTurnEntity entity : discussionTurns) {
            StructuredDiscussionMessageResponse message = readDiscussionMessage(entity.getAnswerText());
            if (message != null) {
                messages.add(message);
            }
        }
        if (!messages.isEmpty()) {
            StructuredDiscussionMessageResponse firstMessage = messages.get(0);
            result.setSessionId(firstMessage.getSessionId());
            result.setTargetKnowledgePointId(firstMessage.getTargetKnowledgePointId());
            result.setDiscussionFocus(messages.stream()
                    .map(StructuredDiscussionMessageResponse::getDiscussionFocus)
                    .distinct()
                    .toList());
            result.setMessages(messages);
            StructuredDiscussionMessageResponse lastMessage = messages.get(messages.size() - 1);
            result.setSynthesisConclusion(lastMessage.getSynthesisConclusion());
            result.setNextAction(lastMessage.getNextAction());
            result.setSkipped("跳过深度讨论".equals(firstMessage.getArgumentTitle()));
            result.setSkipReason(Boolean.TRUE.equals(result.getSkipped()) ? firstMessage.getArgumentContent() : null);
        }
        return result;
    }

    private void writeDiscussionCache(StudySessionEntity studySessionEntity,
                                      StructuredDiscussionResultResponse discussionResult) {
        String stateKey = RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("discussionReady", "true");
        stateValueMap.put("discussionSkipped", String.valueOf(discussionResult.getSkipped()));
        stateValueMap.put("discussionMessageCount", String.valueOf(discussionResult.getMessages().size()));
        stateValueMap.put("discussionFocus", String.join(",", discussionResult.getDiscussionFocus()));
        stateValueMap.put("discussionSynthesisConclusion", discussionResult.getSynthesisConclusion());
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        AiProviderExecutionContext.appendSummary(stateValueMap);
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("discussion", writeDiscussionResult(discussionResult));
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void pushDiscussionEvents(StudySessionEntity studySessionEntity,
                                      StructuredDiscussionResultResponse discussionResult) {
        for (StructuredDiscussionMessageResponse message : discussionResult.getMessages()) {
            LearningSessionStageEventResponse eventResponse = new LearningSessionStageEventResponse();
            eventResponse.setStudySessionId(studySessionEntity.getId());
            eventResponse.setSessionNo(studySessionEntity.getSessionNo());
            eventResponse.setCurrentStage(studySessionEntity.getCurrentStage());
            eventResponse.setSessionStatus(studySessionEntity.getSessionStatus());
            eventResponse.setMessage("讨论消息已生成：" + message.getArgumentTitle());
            eventResponse.setEventTime(LocalDateTime.now());
            try {
                sseEmitterManager.send(String.valueOf(studySessionEntity.getId()), "discussion-turn-generated", eventResponse);
                sseEmitterManager.send(studySessionEntity.getSessionNo(), "discussion-turn-generated", eventResponse);
            } catch (IOException exception) {
                throw new IllegalStateException("讨论 SSE 事件推送失败", exception);
            }
        }
    }

    private String resolveSpeakerRole(StructuredDiscussionMessageResponse message) {
        if ("STUDENT".equals(message.getSpeakerAgent())) {
            return DiscussionRoleEnum.STUDENT.name();
        }
        return DiscussionRoleEnum.ASSISTANT.name();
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
            throw new IllegalStateException("深度讨论依赖诊断结果，请先完成诊断");
        }
        return diagnosisReportEntity;
    }

    private LearningPlanEntity requireLearningPlan(Long studySessionId) {
        LearningPlanEntity learningPlanEntity = learningPlanService.getOne(QueryWrapper.create()
                .from(LearningPlanEntity.class)
                .where("study_session_id = ?", studySessionId));
        if (learningPlanEntity == null) {
            throw new IllegalStateException("深度讨论依赖学习规划，请先生成学习规划");
        }
        return learningPlanEntity;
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
            throw new IllegalStateException("深度讨论读取结构化诊断结果失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String planContent) {
        try {
            return objectMapper.readValue(planContent, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("深度讨论读取结构化学习规划失败", exception);
        }
    }

    private String writeDiscussionMessage(StructuredDiscussionMessageResponse message) {
        try {
            return objectMapper.writeValueAsString(message);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化讨论消息序列化失败", exception);
        }
    }

    private StructuredDiscussionMessageResponse readDiscussionMessage(String messageContent) {
        try {
            return objectMapper.readValue(messageContent, StructuredDiscussionMessageResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private String writeDiscussionResult(StructuredDiscussionResultResponse discussionResult) {
        try {
            return objectMapper.writeValueAsString(discussionResult);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化讨论结果序列化失败", exception);
        }
    }
}
