package com.zhixueban.socrates.session.diagnosis.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mybatisflex.core.query.QueryWrapper;
import com.zhixueban.socrates.common.RedisCacheKeyConstants;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;
import com.zhixueban.socrates.model.enums.DiagnosisStatusEnum;
import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionSetResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.diagnosis.provider.DiagnosisProvider;
import com.zhixueban.socrates.session.diagnosis.service.DiagnosisFlowService;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.model.vo.LearningSessionStageEventResponse;
import com.zhixueban.socrates.service.DiagnosisReportService;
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
 * 诊断流程服务实现。
 *
 * @author Codex
 * @since 0.0.1
 */
@Service
public class DiagnosisFlowServiceImpl implements DiagnosisFlowService {

    /**
     * 默认目标知识点主键。
     */
    private static final Long DEFAULT_TARGET_KNOWLEDGE_POINT_ID = 1L;

    /**
     * 学习会话服务。
     */
    private final StudySessionService studySessionService;

    /**
     * 诊断报告服务。
     */
    private final DiagnosisReportService diagnosisReportService;

    /**
     * 诊断能力提供者。
     */
    private final DiagnosisProvider diagnosisProvider;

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

    public DiagnosisFlowServiceImpl(StudySessionService studySessionService,
                                    DiagnosisReportService diagnosisReportService,
                                    DiagnosisProvider diagnosisProvider,
                                    StringRedisTemplate stringRedisTemplate,
                                    SseEmitterManager sseEmitterManager,
                                    ObjectMapper objectMapper) {
        this.studySessionService = studySessionService;
        this.diagnosisReportService = diagnosisReportService;
        this.diagnosisProvider = diagnosisProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sseEmitterManager = sseEmitterManager;
        this.objectMapper = objectMapper;
    }

    /**
     * 获取诊断题。
     *
     * @param studySessionId 学习会话主键
     * @return 诊断题集合
     */
    @Override
    public DiagnosisQuestionSetResponse getQuestions(Long studySessionId) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        Long targetKnowledgePointId = resolveTargetKnowledgePointId(studySessionId);
        DiagnosisQuestionSetResponse response = diagnosisProvider.getQuestions(studySessionEntity.getId(), targetKnowledgePointId);
        pushDiagnosisEvent(studySessionEntity, "diagnosis-questions-ready", "诊断题已准备完成");
        return response;
    }

    /**
     * 提交诊断答案。
     *
     * @param studySessionId 学习会话主键
     * @param request 提交请求
     * @return 结构化诊断结果
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public StructuredDiagnosisResultResponse submitAnswers(Long studySessionId, DiagnosisAnswerSubmitRequest request) {
        StudySessionEntity studySessionEntity = requireStudySession(studySessionId);
        Long targetKnowledgePointId = resolveRequestTargetKnowledgePointId(request, studySessionId);
        StructuredDiagnosisResultResponse result = diagnosisProvider.evaluate(studySessionId, targetKnowledgePointId, request);
        saveDiagnosisReport(studySessionEntity, result);
        writeDiagnosisCache(studySessionEntity, result);
        pushDiagnosisEvent(studySessionEntity, "diagnosis-result-generated", "结构化诊断结果已生成");
        return result;
    }

    /**
     * 查询诊断结果。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化诊断结果
     */
    @Override
    public StructuredDiagnosisResultResponse getResult(Long studySessionId) {
        requireStudySession(studySessionId);
        DiagnosisReportEntity diagnosisReportEntity = loadDiagnosisReport(studySessionId);
        if (diagnosisReportEntity == null) {
            return null;
        }
        return readStructuredResult(diagnosisReportEntity.getReportContent());
    }

    private void saveDiagnosisReport(StudySessionEntity studySessionEntity,
                                     StructuredDiagnosisResultResponse result) {
        DiagnosisReportEntity diagnosisReportEntity = loadDiagnosisReport(studySessionEntity.getId());
        boolean newReport = diagnosisReportEntity == null;
        if (newReport) {
            diagnosisReportEntity = new DiagnosisReportEntity();
            diagnosisReportEntity.setStudySessionId(studySessionEntity.getId());
            diagnosisReportEntity.setStudentId(studySessionEntity.getStudentId());
        }
        diagnosisReportEntity.setDiagnosisStatus(DiagnosisStatusEnum.COMPLETED.name());
        diagnosisReportEntity.setMisunderstandingSummary(result.getSummary());
        diagnosisReportEntity.setAccelerationIssueFlag(hasTag(result, "FORCE_ACCELERATION_DIRECTION_CONFUSION") ? 1 : 0);
        diagnosisReportEntity.setForceAnalysisIssueFlag(hasTag(result, "NET_FORCE_OMISSION") ? 1 : 0);
        diagnosisReportEntity.setSecondLawIssueFlag(hasTag(result, "MASS_ACCELERATION_RELATION_ERROR") ? 1 : 0);
        diagnosisReportEntity.setReportContent(writeStructuredResult(result));
        if (newReport) {
            diagnosisReportService.save(diagnosisReportEntity);
        } else {
            diagnosisReportService.updateById(diagnosisReportEntity);
        }

        studySessionEntity.setLatestSummary("结构化诊断已完成，可继续推进到已诊断阶段");
        studySessionService.updateById(studySessionEntity);
    }

    private void writeDiagnosisCache(StudySessionEntity studySessionEntity,
                                     StructuredDiagnosisResultResponse result) {
        String stateKey = RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> stateValueMap = new LinkedHashMap<>();
        stateValueMap.put("diagnosisReady", "true");
        stateValueMap.put("diagnosisMastery", String.valueOf(result.getMastery()));
        stateValueMap.put("diagnosisConfidence", String.valueOf(result.getConfidence()));
        stateValueMap.put("diagnosisNeedDiscussion", String.valueOf(result.getNeedDiscussion()));
        stateValueMap.put("diagnosisMisconceptionTags", join(result.getMisconceptionTags()));
        stateValueMap.put("diagnosisProvider", "RULE_BASED");
        stateValueMap.put("canAdvance", "true");
        stateValueMap.put("nextStage", LearningSessionFlowStageEnum.DIAGNOSED.name());
        stateValueMap.put("latestSummary", "结构化诊断已完成，可继续推进到已诊断阶段");
        stateValueMap.put("lastActiveTime", LocalDateTime.now().toString());
        stringRedisTemplate.opsForHash().putAll(stateKey, stateValueMap);

        String sharedKey = RedisCacheKeyConstants.STUDY_SESSION_SHARED_STATE_PREFIX + studySessionEntity.getId();
        Map<String, String> sharedValueMap = new LinkedHashMap<>();
        sharedValueMap.put("sessionId", String.valueOf(studySessionEntity.getId()));
        sharedValueMap.put("studentId", String.valueOf(studySessionEntity.getStudentId()));
        sharedValueMap.put("targetKnowledgePointId", String.valueOf(result.getTargetKnowledgePointId()));
        sharedValueMap.put("currentStage", studySessionEntity.getCurrentStage());
        sharedValueMap.put("diagnosis", writeStructuredResult(result));
        stringRedisTemplate.opsForHash().putAll(sharedKey, sharedValueMap);
    }

    private void pushDiagnosisEvent(StudySessionEntity studySessionEntity,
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
            throw new IllegalStateException("诊断 SSE 事件推送失败", exception);
        }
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

    private Long resolveRequestTargetKnowledgePointId(DiagnosisAnswerSubmitRequest request,
                                                      Long studySessionId) {
        if (request != null && request.getTargetKnowledgePointId() != null) {
            return request.getTargetKnowledgePointId();
        }
        return resolveTargetKnowledgePointId(studySessionId);
    }

    private Long resolveTargetKnowledgePointId(Long studySessionId) {
        Object value = stringRedisTemplate.opsForHash()
                .get(RedisCacheKeyConstants.STUDY_SESSION_STATE_PREFIX + studySessionId, "targetKnowledgePointId");
        if (value == null || String.valueOf(value).isBlank()) {
            return DEFAULT_TARGET_KNOWLEDGE_POINT_ID;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private boolean hasTag(StructuredDiagnosisResultResponse result, String tag) {
        return result.getMisconceptionTags() != null && result.getMisconceptionTags().contains(tag);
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

    private String writeStructuredResult(StructuredDiagnosisResultResponse result) {
        try {
            return objectMapper.writeValueAsString(result);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("结构化诊断结果序列化失败", exception);
        }
    }

    private StructuredDiagnosisResultResponse readStructuredResult(String reportContent) {
        try {
            return objectMapper.readValue(reportContent, StructuredDiagnosisResultResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }
}
