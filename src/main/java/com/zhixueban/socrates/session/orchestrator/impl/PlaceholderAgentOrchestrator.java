package com.zhixueban.socrates.session.orchestrator.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.ExerciseItemEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.session.agent.enums.AgentExecutionStatusEnum;
import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;
import com.zhixueban.socrates.session.agent.model.dto.AgentExecutionResult;
import com.zhixueban.socrates.session.agent.model.dto.AgentMessageEnvelope;
import com.zhixueban.socrates.session.agent.model.dto.AgentMessagePayload;
import com.zhixueban.socrates.session.agent.model.dto.DiagnosticAgentRequest;
import com.zhixueban.socrates.session.agent.model.dto.DiscussionMessageRecord;
import com.zhixueban.socrates.session.agent.model.dto.DiscussionRoundState;
import com.zhixueban.socrates.session.agent.model.dto.LearningSessionSharedState;
import com.zhixueban.socrates.session.agent.model.dto.ModeratorAgentRequest;
import com.zhixueban.socrates.session.agent.model.dto.PlannerAgentRequest;
import com.zhixueban.socrates.session.agent.model.dto.ProAgentRequest;
import com.zhixueban.socrates.session.agent.model.dto.ConAgentRequest;
import com.zhixueban.socrates.session.agent.model.dto.SessionProgressState;
import com.zhixueban.socrates.session.agent.model.dto.SessionStageGateRule;
import com.zhixueban.socrates.session.agent.model.dto.SynthesisAgentRequest;
import com.zhixueban.socrates.session.agent.model.vo.ConAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.DiagnosticAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.ModeratorAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.PlannerAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.ProAgentResponse;
import com.zhixueban.socrates.session.agent.model.vo.SynthesisAgentResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.DiscussionProvider;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.LearningPlanProvider;
import com.zhixueban.socrates.session.model.enums.LearningSessionFlowStageEnum;
import com.zhixueban.socrates.session.orchestrator.AgentOrchestrator;
import com.zhixueban.socrates.session.orchestrator.model.LearningSessionRuntimeContext;
import com.zhixueban.socrates.session.practice.model.vo.StructuredExerciseItemResponse;
import com.zhixueban.socrates.session.practice.provider.ExerciseProvider;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.ResourceProvider;
import com.zhixueban.socrates.session.resource.provider.ResourceReviewProvider;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 占位 Agent 协调器。
 *
 * <p>当前不接真实 AI，仅负责用统一协议驱动第三阶段的占位主流程。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class PlaceholderAgentOrchestrator implements AgentOrchestrator {

    /**
     * 最大讨论轮次。
     */
    private static final int MAX_DISCUSSION_ROUND_COUNT = 2;

    /**
     * 最大返工次数。
     */
    private static final int MAX_REWORK_COUNT = 2;

    /**
     * JSON 序列化工具。
     */
    private final ObjectMapper objectMapper;

    /**
     * 学习规划 Provider。
     */
    private final LearningPlanProvider learningPlanProvider;

    /**
     * 深度讨论 Provider。
     */
    private final DiscussionProvider discussionProvider;

    /**
     * 资源生成 Provider。
     */
    private final ResourceProvider resourceProvider;

    /**
     * 资源审核 Provider。
     */
    private final ResourceReviewProvider resourceReviewProvider;

    /**
     * 练习生成 Provider。
     */
    private final ExerciseProvider exerciseProvider;

    public PlaceholderAgentOrchestrator(ObjectMapper objectMapper,
                                        LearningPlanProvider learningPlanProvider,
                                        DiscussionProvider discussionProvider,
                                        ResourceProvider resourceProvider,
                                        ResourceReviewProvider resourceReviewProvider,
                                        ExerciseProvider exerciseProvider) {
        this.objectMapper = objectMapper;
        this.learningPlanProvider = learningPlanProvider;
        this.discussionProvider = discussionProvider;
        this.resourceProvider = resourceProvider;
        this.resourceReviewProvider = resourceReviewProvider;
        this.exerciseProvider = exerciseProvider;
    }

    /**
     * 推进学习会话。
     *
     * @param runtimeContext 会话运行时上下文
     * @return 执行结果
     */
    @Override
    public AgentExecutionResult advance(LearningSessionRuntimeContext runtimeContext) {
        LearningSessionFlowStageEnum currentStage = LearningSessionFlowStageEnum.valueOf(
                runtimeContext.getCacheState().getCurrentStage()
        );
        LearningSessionSharedState sharedState = buildSharedState(runtimeContext);
        return switch (currentStage) {
            case CREATED -> advanceToDiagnosing(sharedState);
            case DIAGNOSING -> advanceToDiagnosed(sharedState);
            case DIAGNOSED -> advanceToPlanning(sharedState);
            case PLANNING -> advanceToPlanned(sharedState);
            case PLANNED -> advanceToDiscussing(sharedState);
            case DISCUSSING -> advanceToDiscussed(sharedState);
            case DISCUSSED -> advanceToPracticing(sharedState);
            case PRACTICING -> buildNoOpResult(sharedState, currentStage.name(), "练习题已生成，请提交练习答案后完成反思");
            case COMPLETED -> buildNoOpResult(sharedState, currentStage.name(), "学习会话已完成，无需继续推进");
        };
    }

    private AgentExecutionResult advanceToDiagnosing(LearningSessionSharedState sharedState) {
        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.CREATED.name(),
                LearningSessionFlowStageEnum.DIAGNOSING.name(),
                "已进入诊断阶段，请先获取诊断题并提交答案",
                false,
                LearningSessionFlowStageEnum.DIAGNOSING.name(),
                List.of(),
                List.of()
        );
    }

    private AgentExecutionResult advanceToDiagnosed(LearningSessionSharedState sharedState) {
        if (sharedState.getDiagnosis() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.DIAGNOSING.name(),
                    LearningSessionFlowStageEnum.DIAGNOSING.name(),
                    "尚未提交诊断答案，不能进入已诊断阶段",
                    false,
                    LearningSessionFlowStageEnum.DIAGNOSING.name(),
                    List.of(),
                    List.of()
            );
        }

        DiagnosticAgentRequest request = new DiagnosticAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(sharedState.getCurrentStage());
        request.setCacheVersion(sharedState.getCacheVersion());
        DiagnosticAgentResponse response = buildDiagnosticResponse(request, sharedState.getDiagnosis());

        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.DIAGNOSING.name(),
                LearningSessionFlowStageEnum.DIAGNOSED.name(),
                "诊断完成，结构化结果已进入协调器共享状态",
                true,
                LearningSessionFlowStageEnum.PLANNING.name(),
                List.of(LearningAgentTypeEnum.DIAGNOSTIC),
                List.of(response.getOutputMessage())
        );
    }

    private AgentExecutionResult advanceToPlanning(LearningSessionSharedState sharedState) {
        if (sharedState.getDiagnosis() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.DIAGNOSED.name(),
                    LearningSessionFlowStageEnum.DIAGNOSED.name(),
                    "缺少结构化诊断结果，不能进入规划阶段",
                    false,
                    LearningSessionFlowStageEnum.DIAGNOSED.name(),
                    List.of(),
                    List.of()
            );
        }
        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.DIAGNOSED.name(),
                LearningSessionFlowStageEnum.PLANNING.name(),
                "已进入规划阶段，准备根据诊断结果生成学习规划",
                true,
                LearningSessionFlowStageEnum.PLANNED.name(),
                List.of(),
                List.of()
        );
    }

    private AgentExecutionResult advanceToPlanned(LearningSessionSharedState sharedState) {
        PlannerAgentRequest request = new PlannerAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(sharedState.getCurrentStage());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setDiagnosisSummary(sharedState.getDiagnosis() == null ? null : sharedState.getDiagnosis().getMisunderstandingSummary());
        if (sharedState.getDiagnosis() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.PLANNING.name(),
                    LearningSessionFlowStageEnum.PLANNING.name(),
                    "缺少结构化诊断结果，不能生成学习规划",
                    false,
                    LearningSessionFlowStageEnum.PLANNING.name(),
                    List.of(),
                    List.of()
            );
        }

        PlannerAgentResponse response = sharedState.getLearningPlan() == null
                ? buildPlannerResponse(request, learningPlanProvider.generate(toStructuredDiagnosisResult(sharedState)))
                : buildPlannerResponse(request, sharedState.getLearningPlan());
        sharedState.setLearningPlan(response);

        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.PLANNING.name(),
                LearningSessionFlowStageEnum.PLANNED.name(),
                "学习规划完成，已根据诊断结果生成结构化路径",
                true,
                LearningSessionFlowStageEnum.DISCUSSING.name(),
                List.of(LearningAgentTypeEnum.PLANNER),
                List.of(response.getOutputMessage())
        );
    }

    private AgentExecutionResult advanceToDiscussing(LearningSessionSharedState sharedState) {
        if (sharedState.getLearningPlan() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.PLANNED.name(),
                    LearningSessionFlowStageEnum.PLANNED.name(),
                    "缺少结构化学习规划，不能进入讨论阶段",
                    false,
                    LearningSessionFlowStageEnum.PLANNED.name(),
                    List.of(),
                    List.of()
            );
        }
        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.PLANNED.name(),
                LearningSessionFlowStageEnum.DISCUSSING.name(),
                Boolean.TRUE.equals(sharedState.getLearningPlan().getNeedDiscussion())
                        ? "开始进入深度讨论"
                        : "学习规划不要求深度讨论，将生成跳过讨论记录",
                true,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                List.of(),
                List.of()
        );
    }

    private AgentExecutionResult advanceToDiscussed(LearningSessionSharedState sharedState) {
        if (sharedState.getLearningPlan() == null || sharedState.getDiagnosis() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.DISCUSSING.name(),
                    LearningSessionFlowStageEnum.DISCUSSING.name(),
                    "缺少学习规划或诊断结果，不能生成讨论记录",
                    false,
                    LearningSessionFlowStageEnum.DISCUSSING.name(),
                    List.of(),
                    List.of()
            );
        }

        StructuredDiscussionResultResponse discussionResult = discussionProvider.generate(
                toStructuredLearningPlan(sharedState.getLearningPlan()),
                toStructuredDiagnosisResult(sharedState)
        );
        List<AgentMessageEnvelope> messages = buildDiscussionMessages(discussionResult);
        List<LearningAgentTypeEnum> executedAgents = messages.stream()
                .map(AgentMessageEnvelope::getAgentType)
                .distinct()
                .toList();
        sharedState.setDiscussionRounds(buildDiscussionRoundStates(discussionResult));

        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.DISCUSSING.name(),
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                Boolean.TRUE.equals(discussionResult.getSkipped())
                        ? "已根据学习规划跳过深度讨论"
                        : "深度讨论完成，已基于学习规划生成结构化讨论记录",
                true,
                LearningSessionFlowStageEnum.PRACTICING.name(),
                executedAgents,
                messages
        );
    }

    private AgentExecutionResult advanceToPracticing(LearningSessionSharedState sharedState) {
        if (sharedState.getDiagnosis() == null || sharedState.getLearningPlan() == null) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    "缺少诊断或学习规划，不能生成资源包",
                    false,
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    List.of(),
                    List.of()
            );
        }
        if (sharedState.getDiscussionRounds().isEmpty()) {
            return buildResult(
                    sharedState,
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    "缺少结构化讨论记录，不能生成资源包",
                    false,
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    List.of(),
                    List.of()
            );
        }
        StructuredDiscussionResultResponse discussionResult = toStructuredDiscussionResult(sharedState);
        StructuredResourceBundleResponse resourceBundle = sharedState.getResourceBundle() == null
                ? generateReviewedResourceBundle(sharedState, discussionResult)
                : sharedState.getResourceBundle();
        sharedState.setResourceBundle(resourceBundle);
        if (sharedState.getExerciseItems().isEmpty()) {
            sharedState.setExerciseItems(exerciseProvider.generate(
                    toStructuredDiagnosisResult(sharedState),
                    toStructuredLearningPlan(sharedState.getLearningPlan()),
                    discussionResult,
                    resourceBundle
            ));
        }
        List<AgentMessageEnvelope> messages = List.of(buildResourceMessage(resourceBundle));
        return buildResult(
                sharedState,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                LearningSessionFlowStageEnum.PRACTICING.name(),
                "资源包已生成并完成审核，练习题已生成，等待提交练习答案",
                false,
                LearningSessionFlowStageEnum.COMPLETED.name(),
                List.of(LearningAgentTypeEnum.SYNTHESIS),
                messages
        );
    }

    private AgentExecutionResult buildNoOpResult(LearningSessionSharedState sharedState,
                                                 String stage,
                                                 String latestSummary) {
        AgentExecutionResult result = new AgentExecutionResult();
        result.setSessionId(sharedState.getSessionId());
        result.setSourceStage(stage);
        result.setTargetStage(stage);
        result.setExecutionStatus(AgentExecutionStatusEnum.NO_OP);
        result.setLatestSummary(latestSummary);
        result.setCanAdvance(false);
        result.setNextStage(null);
        sharedState.setCurrentStage(stage);
        sharedState.setCurrentProgress(buildProgressState(
                sharedState,
                stage,
                false,
                null,
                latestSummary
        ));
        result.setSharedState(sharedState);
        return result;
    }

    private AgentExecutionResult buildResult(LearningSessionSharedState sharedState,
                                             String sourceStage,
                                             String targetStage,
                                             String latestSummary,
                                             boolean canAdvance,
                                             String nextStage,
                                             List<LearningAgentTypeEnum> executedAgents,
                                             List<AgentMessageEnvelope> generatedMessages) {
        AgentExecutionResult result = new AgentExecutionResult();
        result.setSessionId(sharedState.getSessionId());
        result.setSourceStage(sourceStage);
        result.setTargetStage(targetStage);
        result.setExecutionStatus(AgentExecutionStatusEnum.SUCCESS);
        result.setExecutedAgents(executedAgents);
        result.setGeneratedMessages(generatedMessages);
        result.setLatestSummary(latestSummary);
        result.setCanAdvance(canAdvance);
        result.setNextStage(nextStage);
        sharedState.setCurrentStage(targetStage);
        sharedState.setCurrentProgress(buildProgressState(
                sharedState,
                targetStage,
                canAdvance,
                nextStage,
                latestSummary
        ));
        sharedState.setCacheVersion(sharedState.getCacheVersion() == null ? 1 : sharedState.getCacheVersion() + 1);
        result.setSharedState(sharedState);
        return result;
    }

    private LearningSessionSharedState buildSharedState(LearningSessionRuntimeContext runtimeContext) {
        LearningSessionSharedState sharedState = new LearningSessionSharedState();
        sharedState.setSessionId(runtimeContext.getStudySession().getId());
        sharedState.setSessionNo(runtimeContext.getStudySession().getSessionNo());
        sharedState.setStudentId(runtimeContext.getStudySession().getStudentId());
        sharedState.setTargetKnowledgePointId(1L);
        sharedState.setCurrentStage(runtimeContext.getCacheState().getCurrentStage());
        sharedState.setCacheVersion(runtimeContext.getCacheState().getCacheVersion());
        sharedState.setDiagnosis(buildDiagnosisFromReport(runtimeContext.getDiagnosisReport(), sharedState));
        sharedState.setLearningPlan(buildLearningPlanFromEntity(runtimeContext.getLearningPlan(), sharedState));
        sharedState.setDiscussionRounds(buildDiscussionRoundStatesFromEntities(runtimeContext.getDiscussionTurns()));
        sharedState.setResourceBundle(buildResourceBundleFromEntity(runtimeContext.getResourceBundle()));
        sharedState.setExerciseItems(buildExerciseItemsFromEntities(runtimeContext.getExerciseItems()));
        sharedState.setCurrentProgress(buildProgressState(
                sharedState,
                runtimeContext.getCacheState().getCurrentStage(),
                runtimeContext.getCacheState().getCanAdvance(),
                runtimeContext.getCacheState().getNextStage(),
                runtimeContext.getCacheState().getLatestSummary()
        ));
        return sharedState;
    }

    private SessionProgressState buildProgressState(LearningSessionSharedState sharedState,
                                                    String currentStage,
                                                    Boolean canAdvance,
                                                    String nextStage,
                                                    String latestSummary) {
        SessionStageGateRule gateRule = buildGateRule(LearningSessionFlowStageEnum.valueOf(currentStage));
        SessionProgressState progressState = new SessionProgressState();
        progressState.setCurrentTurnNo(sharedState.getDiscussionRounds().isEmpty() ? 0 : sharedState.getDiscussionRounds().size());
        progressState.setMaxDiscussionRoundCount(gateRule.getMaxDiscussionRoundCount());
        progressState.setCurrentReworkCount(0);
        progressState.setMaxReworkCount(gateRule.getMaxReworkCount());
        progressState.setCanAdvance(canAdvance);
        progressState.setNextStage(nextStage);
        progressState.setLatestSummary(latestSummary);
        return progressState;
    }

    private SessionStageGateRule buildGateRule(LearningSessionFlowStageEnum stage) {
        SessionStageGateRule gateRule = new SessionStageGateRule();
        gateRule.setStage(stage);
        gateRule.setMaxDiscussionRoundCount(MAX_DISCUSSION_ROUND_COUNT);
        gateRule.setMaxReworkCount(MAX_REWORK_COUNT);
        gateRule.setTerminalStage(stage == LearningSessionFlowStageEnum.COMPLETED);
        gateRule.setEntryCondition("进入 " + stage.name() + " 阶段前需满足上阶段已完成");
        gateRule.setExitCondition("完成 " + stage.name() + " 阶段的结构化输出后允许推进");
        return gateRule;
    }

    private DiagnosticAgentResponse buildDiagnosticResponse(DiagnosticAgentRequest request,
                                                            DiagnosticAgentResponse existingDiagnosis) {
        DiagnosticAgentResponse response = existingDiagnosis;
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.DIAGNOSTIC);
        response.setMessageType(AgentMessageTypeEnum.DIAGNOSIS_REPORT);
        response.setCurrentStage(LearningSessionFlowStageEnum.DIAGNOSED.name());
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("accelerationIssueFlag", response.getAccelerationIssueFlag());
        structuredContent.put("forceAnalysisIssueFlag", response.getForceAnalysisIssueFlag());
        structuredContent.put("secondLawIssueFlag", response.getSecondLawIssueFlag());
        structuredContent.put("diagnosisContent", response.getDiagnosisContent());
        structuredContent.put("targetKnowledgePointId", response.getTargetKnowledgePointId());
        structuredContent.put("mastery", response.getMastery());
        structuredContent.put("confidence", response.getConfidence());
        structuredContent.put("prerequisiteGaps", response.getPrerequisiteGaps());
        structuredContent.put("misconceptionTags", response.getMisconceptionTags());
        structuredContent.put("needDiscussion", response.getNeedDiscussion());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.DIAGNOSTIC,
                AgentMessageTypeEnum.DIAGNOSIS_REPORT,
                LearningSessionFlowStageEnum.DIAGNOSED.name(),
                "力学基础诊断结果",
                response.getMisunderstandingSummary(),
                structuredContent
        ));
        return response;
    }

    private DiagnosticAgentResponse buildDiagnosisFromReport(DiagnosisReportEntity diagnosisReportEntity,
                                                             LearningSessionSharedState sharedState) {
        if (diagnosisReportEntity == null || diagnosisReportEntity.getReportContent() == null) {
            return null;
        }
        StructuredDiagnosisResultResponse structuredResult = readStructuredDiagnosisResult(diagnosisReportEntity.getReportContent());
        DiagnosticAgentResponse response = new DiagnosticAgentResponse();
        response.setSessionId(sharedState.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.DIAGNOSTIC);
        response.setMessageType(AgentMessageTypeEnum.DIAGNOSIS_REPORT);
        response.setCurrentStage(LearningSessionFlowStageEnum.DIAGNOSED.name());
        response.setMisunderstandingSummary(diagnosisReportEntity.getMisunderstandingSummary());
        response.setDiagnosisContent(diagnosisReportEntity.getReportContent());
        response.setAccelerationIssueFlag(diagnosisReportEntity.getAccelerationIssueFlag());
        response.setForceAnalysisIssueFlag(diagnosisReportEntity.getForceAnalysisIssueFlag());
        response.setSecondLawIssueFlag(diagnosisReportEntity.getSecondLawIssueFlag());
        if (structuredResult == null) {
            response.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
            return response;
        }
        response.setTargetKnowledgePointId(structuredResult.getTargetKnowledgePointId());
        response.setMastery(structuredResult.getMastery());
        response.setConfidence(structuredResult.getConfidence());
        response.setPrerequisiteGaps(structuredResult.getPrerequisiteGaps());
        response.setMisconceptionTags(structuredResult.getMisconceptionTags());
        response.setEvidence(structuredResult.getEvidence());
        response.setNeedDiscussion(structuredResult.getNeedDiscussion());
        return response;
    }

    private StructuredDiagnosisResultResponse readStructuredDiagnosisResult(String reportContent) {
        try {
            return objectMapper.readValue(reportContent, StructuredDiagnosisResultResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private StructuredDiagnosisResultResponse toStructuredDiagnosisResult(LearningSessionSharedState sharedState) {
        DiagnosticAgentResponse diagnosis = sharedState.getDiagnosis();
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(sharedState.getSessionId());
        response.setTargetKnowledgePointId(diagnosis.getTargetKnowledgePointId());
        response.setMastery(diagnosis.getMastery());
        response.setConfidence(diagnosis.getConfidence());
        response.setPrerequisiteGaps(diagnosis.getPrerequisiteGaps());
        response.setMisconceptionTags(diagnosis.getMisconceptionTags());
        response.setEvidence(diagnosis.getEvidence());
        response.setNeedDiscussion(diagnosis.getNeedDiscussion());
        response.setSummary(diagnosis.getMisunderstandingSummary());
        return response;
    }

    private PlannerAgentResponse buildLearningPlanFromEntity(LearningPlanEntity learningPlanEntity,
                                                             LearningSessionSharedState sharedState) {
        if (learningPlanEntity == null || learningPlanEntity.getRecommendedSteps() == null) {
            return null;
        }
        StructuredLearningPlanResponse learningPlan = readLearningPlan(learningPlanEntity.getRecommendedSteps());
        if (learningPlan == null) {
            return null;
        }
        PlannerAgentRequest request = new PlannerAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(sharedState.getCurrentStage());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setDiagnosisSummary(sharedState.getDiagnosis() == null ? null : sharedState.getDiagnosis().getMisunderstandingSummary());
        return buildPlannerResponse(request, learningPlan);
    }

    private String resolvePlanTitle(StructuredLearningPlanResponse learningPlan) {
        return switch (learningPlan.getPathType()) {
            case "PREREQUISITE_REPAIR" -> "牛顿第二定律前序补弱规划";
            case "MISCONCEPTION_DISCUSSION" -> "牛顿第二定律误区讨论规划";
            default -> "牛顿第二定律进阶巩固规划";
        };
    }

    private String writeLearningPlan(StructuredLearningPlanResponse learningPlan) {
        try {
            return objectMapper.writeValueAsString(learningPlan);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("协调器序列化结构化学习规划失败", exception);
        }
    }

    private StructuredLearningPlanResponse readLearningPlan(String planContent) {
        try {
            return objectMapper.readValue(planContent, StructuredLearningPlanResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private StructuredLearningPlanResponse toStructuredLearningPlan(PlannerAgentResponse plannerAgentResponse) {
        StructuredLearningPlanResponse learningPlan = readLearningPlan(plannerAgentResponse.getRecommendedSteps());
        if (learningPlan != null) {
            return learningPlan;
        }
        learningPlan = new StructuredLearningPlanResponse();
        learningPlan.setSessionId(plannerAgentResponse.getSessionId());
        learningPlan.setTargetKnowledgePointId(plannerAgentResponse.getTargetKnowledgePointId());
        learningPlan.setSessionGoal(plannerAgentResponse.getPlanGoal());
        learningPlan.setPathType(plannerAgentResponse.getPathType());
        learningPlan.setPrerequisiteRepairItems(plannerAgentResponse.getPrerequisiteRepairItems());
        learningPlan.setDiscussionFocus(plannerAgentResponse.getDiscussionFocus());
        learningPlan.setResourceRequirements(plannerAgentResponse.getResourceRequirements());
        learningPlan.setExercisePlan(plannerAgentResponse.getExercisePlan());
        learningPlan.setNeedDiscussion(plannerAgentResponse.getNeedDiscussion());
        learningPlan.setEstimatedMinutes(plannerAgentResponse.getEstimatedMinutes());
        learningPlan.setPlanningReason(plannerAgentResponse.getPlanningReason());
        return learningPlan;
    }

    private StructuredResourceBundleResponse generateReviewedResourceBundle(LearningSessionSharedState sharedState,
                                                                            StructuredDiscussionResultResponse discussionResult) {
        StructuredResourceBundleResponse resourceBundle = null;
        ResourceReviewResultResponse reviewResult = null;
        for (int retryCount = 0; retryCount <= MAX_REWORK_COUNT; retryCount++) {
            resourceBundle = resourceProvider.generate(
                    toStructuredDiagnosisResult(sharedState),
                    toStructuredLearningPlan(sharedState.getLearningPlan()),
                    discussionResult,
                    retryCount
            );
            reviewResult = resourceReviewProvider.review(resourceBundle, toStructuredDiagnosisResult(sharedState), discussionResult);
            resourceBundle.setReviewStatus(Boolean.TRUE.equals(reviewResult.getPassed()) ? "PASSED" : "FAILED");
            resourceBundle.setReviewIssues(reviewResult.getIssues());
            resourceBundle.setRetryCount(reviewResult.getRetryCount());
            resourceBundle.setReviewedAt(reviewResult.getReviewedAt());
            if (Boolean.TRUE.equals(reviewResult.getPassed())) {
                break;
            }
        }
        return resourceBundle;
    }

    private AgentMessageEnvelope buildResourceMessage(StructuredResourceBundleResponse resourceBundle) {
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("targetKnowledgePointId", resourceBundle.getTargetKnowledgePointId());
        structuredContent.put("resourceType", resourceBundle.getResourceType());
        structuredContent.put("difficultyLevel", resourceBundle.getDifficultyLevel());
        structuredContent.put("reviewStatus", resourceBundle.getReviewStatus());
        structuredContent.put("reviewIssues", resourceBundle.getReviewIssues());
        structuredContent.put("retryCount", resourceBundle.getRetryCount());
        return buildMessage(
                resourceBundle.getSessionId(),
                LearningAgentTypeEnum.SYNTHESIS,
                AgentMessageTypeEnum.SESSION_SUMMARY,
                LearningSessionFlowStageEnum.COMPLETED.name(),
                resourceBundle.getTitle(),
                resourceBundle.getDiscussionSummary(),
                structuredContent
        );
    }

    private StructuredDiscussionResultResponse toStructuredDiscussionResult(LearningSessionSharedState sharedState) {
        StructuredDiscussionResultResponse result = new StructuredDiscussionResultResponse();
        List<StructuredDiscussionMessageResponse> messages = new ArrayList<>();
        for (DiscussionRoundState roundState : sharedState.getDiscussionRounds()) {
            for (DiscussionMessageRecord messageRecord : roundState.getMessageRecords()) {
                StructuredDiscussionMessageResponse message = readDiscussionMessage(messageRecord.getContent());
                if (message != null) {
                    messages.add(message);
                }
            }
        }
        result.setSessionId(sharedState.getSessionId());
        result.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        result.setMessages(messages);
        result.setDiscussionFocus(messages.stream()
                .map(StructuredDiscussionMessageResponse::getDiscussionFocus)
                .distinct()
                .toList());
        if (!messages.isEmpty()) {
            StructuredDiscussionMessageResponse firstMessage = messages.get(0);
            StructuredDiscussionMessageResponse lastMessage = messages.get(messages.size() - 1);
            result.setSynthesisConclusion(lastMessage.getSynthesisConclusion());
            result.setNextAction(lastMessage.getNextAction());
            result.setSkipped("跳过深度讨论".equals(firstMessage.getArgumentTitle()));
            result.setSkipReason(Boolean.TRUE.equals(result.getSkipped()) ? firstMessage.getArgumentContent() : null);
        }
        if (result.getSynthesisConclusion() == null || result.getSynthesisConclusion().isBlank()) {
            result.setSynthesisConclusion(messages.isEmpty() ? "" : messages.get(messages.size() - 1).getArgumentContent());
        }
        return result;
    }

    private List<DiscussionRoundState> buildDiscussionRoundStatesFromEntities(List<DiscussionTurnEntity> discussionTurns) {
        if (discussionTurns == null || discussionTurns.isEmpty()) {
            return new ArrayList<>();
        }
        DiscussionRoundState roundState = new DiscussionRoundState();
        roundState.setRoundNo(1);
        roundState.setMaxRoundNo(MAX_DISCUSSION_ROUND_COUNT);
        roundState.setFinished(true);
        roundState.setStudentInterventionPlaceholder("预留学生在讨论中插入追问或回答的占位字段");
        List<DiscussionMessageRecord> messageRecords = new ArrayList<>();
        for (DiscussionTurnEntity discussionTurn : discussionTurns) {
            StructuredDiscussionMessageResponse message = readDiscussionMessage(discussionTurn.getAnswerText());
            if (message == null) {
                continue;
            }
            if (roundState.getRoundTopic() == null) {
                roundState.setRoundTopic(message.getDiscussionFocus());
            }
            messageRecords.add(toDiscussionMessageRecord(message));
        }
        roundState.setMessageRecords(messageRecords);
        return messageRecords.isEmpty() ? new ArrayList<>() : List.of(roundState);
    }

    private StructuredDiscussionMessageResponse readDiscussionMessage(String messageContent) {
        try {
            return objectMapper.readValue(messageContent, StructuredDiscussionMessageResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private StructuredResourceBundleResponse buildResourceBundleFromEntity(ResourceBundleEntity resourceBundleEntity) {
        if (resourceBundleEntity == null || resourceBundleEntity.getContentSnapshot() == null) {
            return null;
        }
        try {
            return objectMapper.readValue(resourceBundleEntity.getContentSnapshot(), StructuredResourceBundleResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private List<StructuredExerciseItemResponse> buildExerciseItemsFromEntities(List<ExerciseItemEntity> exerciseItemEntities) {
        if (exerciseItemEntities == null || exerciseItemEntities.isEmpty()) {
            return new ArrayList<>();
        }
        List<StructuredExerciseItemResponse> items = new ArrayList<>();
        for (ExerciseItemEntity entity : exerciseItemEntities) {
            StructuredExerciseItemResponse item = readExerciseItem(entity.getAnalysisContent());
            if (item == null) {
                continue;
            }
            item.setExerciseItemId(entity.getId());
            item.setResourceBundleId(entity.getResourceBundleId());
            item.setTargetKnowledgePointId(entity.getPrimaryKnowledgePointId());
            item.setQuestionType(entity.getItemType());
            item.setDifficultyLevel(entity.getDifficultyLevel());
            item.setCreatedAt(entity.getCreatedTime());
            items.add(item);
        }
        return items;
    }

    private StructuredExerciseItemResponse readExerciseItem(String itemContent) {
        try {
            return objectMapper.readValue(itemContent, StructuredExerciseItemResponse.class);
        } catch (JsonProcessingException exception) {
            return null;
        }
    }

    private List<AgentMessageEnvelope> buildDiscussionMessages(StructuredDiscussionResultResponse discussionResult) {
        List<AgentMessageEnvelope> messages = new ArrayList<>();
        for (StructuredDiscussionMessageResponse discussionMessage : discussionResult.getMessages()) {
            LearningAgentTypeEnum agentType = LearningAgentTypeEnum.valueOf(discussionMessage.getSpeakerAgent());
            AgentMessageTypeEnum messageType = AgentMessageTypeEnum.valueOf(discussionMessage.getMessageType());
            Map<String, Object> structuredContent = new LinkedHashMap<>();
            structuredContent.put("discussionFocus", discussionMessage.getDiscussionFocus());
            structuredContent.put("roundNo", discussionMessage.getRoundNo());
            structuredContent.put("evidence", discussionMessage.getEvidence());
            structuredContent.put("misconceptionTarget", discussionMessage.getMisconceptionTarget());
            structuredContent.put("studentIntervention", discussionMessage.getStudentIntervention());
            structuredContent.put("synthesisConclusion", discussionMessage.getSynthesisConclusion());
            structuredContent.put("nextAction", discussionMessage.getNextAction());
            messages.add(buildMessage(
                    discussionMessage.getSessionId(),
                    agentType,
                    messageType,
                    LearningSessionFlowStageEnum.DISCUSSED.name(),
                    discussionMessage.getArgumentTitle(),
                    discussionMessage.getArgumentContent(),
                    structuredContent
            ));
        }
        return messages;
    }

    private List<DiscussionRoundState> buildDiscussionRoundStates(StructuredDiscussionResultResponse discussionResult) {
        List<DiscussionRoundState> roundStates = new ArrayList<>();
        List<Integer> roundNumbers = discussionResult.getMessages().stream()
                .map(StructuredDiscussionMessageResponse::getRoundNo)
                .distinct()
                .toList();
        for (Integer roundNo : roundNumbers) {
            DiscussionRoundState roundState = new DiscussionRoundState();
            roundState.setRoundNo(roundNo);
            roundState.setMaxRoundNo(MAX_DISCUSSION_ROUND_COUNT);
            roundState.setRoundTopic(String.join(",", discussionResult.getDiscussionFocus()));
            roundState.setFinished(true);
            roundState.setStudentInterventionPlaceholder("预留学生在讨论中插入追问或回答的占位字段");
            roundState.setMessageRecords(discussionResult.getMessages().stream()
                    .filter(message -> roundNo.equals(message.getRoundNo()))
                    .map(this::toDiscussionMessageRecord)
                    .toList());
            roundStates.add(roundState);
        }
        return roundStates;
    }

    private DiscussionMessageRecord toDiscussionMessageRecord(StructuredDiscussionMessageResponse discussionMessage) {
        DiscussionMessageRecord record = new DiscussionMessageRecord();
        record.setTurnNo(discussionMessage.getRoundNo());
        record.setSpeakerAgentType(LearningAgentTypeEnum.valueOf(discussionMessage.getSpeakerAgent()));
        record.setMessageType(AgentMessageTypeEnum.valueOf(discussionMessage.getMessageType()));
        record.setSpeakerRole(discussionMessage.getSpeakerAgent());
        record.setSummary(discussionMessage.getArgumentTitle());
        record.setContent(writeDiscussionMessage(discussionMessage));
        record.setStudentInterventionPlaceholder(discussionMessage.getStudentIntervention());
        record.setCreatedTime(discussionMessage.getCreatedAt());
        return record;
    }

    private String writeDiscussionMessage(StructuredDiscussionMessageResponse discussionMessage) {
        try {
            return objectMapper.writeValueAsString(discussionMessage);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("协调器序列化结构化讨论消息失败", exception);
        }
    }

    private PlannerAgentResponse buildPlannerResponse(PlannerAgentRequest request,
                                                      StructuredLearningPlanResponse learningPlan) {
        PlannerAgentResponse response = new PlannerAgentResponse();
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.PLANNER);
        response.setMessageType(AgentMessageTypeEnum.LEARNING_PLAN);
        response.setCurrentStage(LearningSessionFlowStageEnum.PLANNED.name());
        response.setPlanTitle(resolvePlanTitle(learningPlan));
        response.setPlanGoal(learningPlan.getSessionGoal());
        response.setRecommendedSteps(writeLearningPlan(learningPlan));
        response.setFocusKnowledgeCodes(String.join(",", learningPlan.getDiscussionFocus()));
        response.setTargetKnowledgePointId(learningPlan.getTargetKnowledgePointId());
        response.setPathType(learningPlan.getPathType());
        response.setPrerequisiteRepairItems(learningPlan.getPrerequisiteRepairItems());
        response.setDiscussionFocus(learningPlan.getDiscussionFocus());
        response.setResourceRequirements(learningPlan.getResourceRequirements());
        response.setExercisePlan(learningPlan.getExercisePlan());
        response.setNeedDiscussion(learningPlan.getNeedDiscussion());
        response.setEstimatedMinutes(learningPlan.getEstimatedMinutes());
        response.setPlanningReason(learningPlan.getPlanningReason());
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("recommendedSteps", response.getRecommendedSteps());
        structuredContent.put("focusKnowledgeCodes", response.getFocusKnowledgeCodes());
        structuredContent.put("diagnosisSummary", request.getDiagnosisSummary());
        structuredContent.put("pathType", response.getPathType());
        structuredContent.put("prerequisiteRepairItems", response.getPrerequisiteRepairItems());
        structuredContent.put("discussionFocus", response.getDiscussionFocus());
        structuredContent.put("resourceRequirements", response.getResourceRequirements());
        structuredContent.put("exercisePlan", response.getExercisePlan());
        structuredContent.put("needDiscussion", response.getNeedDiscussion());
        structuredContent.put("estimatedMinutes", response.getEstimatedMinutes());
        structuredContent.put("planningReason", response.getPlanningReason());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.PLANNER,
                AgentMessageTypeEnum.LEARNING_PLAN,
                LearningSessionFlowStageEnum.PLANNED.name(),
                response.getPlanTitle(),
                response.getPlanGoal(),
                structuredContent
        ));
        return response;
    }

    private PlannerAgentResponse buildPlannerResponse(PlannerAgentRequest request,
                                                      PlannerAgentResponse existingPlan) {
        StructuredLearningPlanResponse learningPlan = readLearningPlan(existingPlan.getRecommendedSteps());
        if (learningPlan == null) {
            return existingPlan;
        }
        return buildPlannerResponse(request, learningPlan);
    }

    private ModeratorAgentResponse buildModeratorResponse(LearningSessionSharedState sharedState) {
        ModeratorAgentRequest request = new ModeratorAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSING.name());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setRoundNo(1);
        request.setDiscussionTopic("合力方向与加速度方向关系");

        ModeratorAgentResponse response = new ModeratorAgentResponse();
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.MODERATOR);
        response.setMessageType(AgentMessageTypeEnum.DISCUSSION_BRIEF);
        response.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSED.name());
        response.setRoundNo(request.getRoundNo());
        response.setDiscussionTopic(request.getDiscussionTopic());
        response.setDiscussionBrief("请围绕斜面下滑场景，先从合力方向判断，再推导加速度方向。");
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("roundNo", response.getRoundNo());
        structuredContent.put("discussionTopic", response.getDiscussionTopic());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.MODERATOR,
                AgentMessageTypeEnum.DISCUSSION_BRIEF,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                "讨论引导简报",
                response.getDiscussionBrief(),
                structuredContent
        ));
        return response;
    }

    private ProAgentResponse buildProResponse(LearningSessionSharedState sharedState) {
        ProAgentRequest request = new ProAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSING.name());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setRoundNo(1);
        request.setThesis("加速度方向总与合力方向一致");

        ProAgentResponse response = new ProAgentResponse();
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.PRO);
        response.setMessageType(AgentMessageTypeEnum.THESIS_ARGUMENT);
        response.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSED.name());
        response.setRoundNo(request.getRoundNo());
        response.setArgumentTitle("正方论证");
        response.setThesisArgument("在斜面下滑问题中，应先分析重力、支持力和摩擦力，合力方向一旦确定，加速度方向就与合力方向保持一致。");
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("roundNo", response.getRoundNo());
        structuredContent.put("thesis", request.getThesis());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.PRO,
                AgentMessageTypeEnum.THESIS_ARGUMENT,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                response.getArgumentTitle(),
                response.getThesisArgument(),
                structuredContent
        ));
        return response;
    }

    private ConAgentResponse buildConResponse(LearningSessionSharedState sharedState) {
        ConAgentRequest request = new ConAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSING.name());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setRoundNo(1);
        request.setThesis("不能直接凭运动方向判断加速度方向");

        ConAgentResponse response = new ConAgentResponse();
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.CON);
        response.setMessageType(AgentMessageTypeEnum.COUNTER_ARGUMENT);
        response.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSED.name());
        response.setRoundNo(request.getRoundNo());
        response.setArgumentTitle("反方论证");
        response.setCounterArgument("若只依据物体当前运动方向判断加速度，容易忽略减速或受摩擦反向作用的情形，因此必须回到受力分析。");
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("roundNo", response.getRoundNo());
        structuredContent.put("thesis", request.getThesis());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.CON,
                AgentMessageTypeEnum.COUNTER_ARGUMENT,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                response.getArgumentTitle(),
                response.getCounterArgument(),
                structuredContent
        ));
        return response;
    }

    private SynthesisAgentResponse buildSynthesisResponse(LearningSessionSharedState sharedState) {
        SynthesisAgentRequest request = new SynthesisAgentRequest();
        request.setSessionId(sharedState.getSessionId());
        request.setStudentId(sharedState.getStudentId());
        request.setTargetKnowledgePointId(sharedState.getTargetKnowledgePointId());
        request.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSING.name());
        request.setCacheVersion(sharedState.getCacheVersion());
        request.setRoundNo(1);
        request.setDiscussionTopic("合力方向与加速度方向关系");

        SynthesisAgentResponse response = new SynthesisAgentResponse();
        response.setSessionId(request.getSessionId());
        response.setAgentType(LearningAgentTypeEnum.SYNTHESIS);
        response.setMessageType(AgentMessageTypeEnum.SYNTHESIS_ARGUMENT);
        response.setCurrentStage(LearningSessionFlowStageEnum.DISCUSSED.name());
        response.setRoundNo(request.getRoundNo());
        response.setSynthesisTitle("综合结论");
        response.setSynthesisArgument("受力分析是判断加速度方向的前提，只有先确定合力方向，才能避免把速度方向误当成加速度方向。");
        response.setSessionSummary("第一轮讨论聚焦合力与加速度方向关系");
        Map<String, Object> structuredContent = new LinkedHashMap<>();
        structuredContent.put("roundNo", response.getRoundNo());
        structuredContent.put("discussionTopic", request.getDiscussionTopic());
        structuredContent.put("sessionSummary", response.getSessionSummary());
        response.setOutputMessage(buildMessage(
                request.getSessionId(),
                LearningAgentTypeEnum.SYNTHESIS,
                AgentMessageTypeEnum.SYNTHESIS_ARGUMENT,
                LearningSessionFlowStageEnum.DISCUSSED.name(),
                response.getSynthesisTitle(),
                response.getSynthesisArgument(),
                structuredContent
        ));
        return response;
    }

    private DiscussionRoundState buildDiscussionRoundState(ModeratorAgentResponse moderatorResponse,
                                                           ProAgentResponse proResponse,
                                                           ConAgentResponse conResponse,
                                                           SynthesisAgentResponse synthesisResponse) {
        DiscussionRoundState roundState = new DiscussionRoundState();
        roundState.setRoundNo(1);
        roundState.setMaxRoundNo(MAX_DISCUSSION_ROUND_COUNT);
        roundState.setRoundTopic("合力方向与加速度方向关系");
        roundState.setFinished(true);
        roundState.setStudentInterventionPlaceholder("预留学生在讨论中插入追问或回答的占位字段");

        List<DiscussionMessageRecord> records = new ArrayList<>();
        records.add(buildDiscussionRecord(moderatorResponse.getRoundNo(), moderatorResponse.getAgentType(),
                moderatorResponse.getMessageType(), "MODERATOR", "引导讨论", moderatorResponse.getDiscussionBrief()));
        records.add(buildDiscussionRecord(proResponse.getRoundNo(), proResponse.getAgentType(),
                proResponse.getMessageType(), "PRO", proResponse.getArgumentTitle(), proResponse.getThesisArgument()));
        records.add(buildDiscussionRecord(conResponse.getRoundNo(), conResponse.getAgentType(),
                conResponse.getMessageType(), "CON", conResponse.getArgumentTitle(), conResponse.getCounterArgument()));
        records.add(buildDiscussionRecord(synthesisResponse.getRoundNo(), synthesisResponse.getAgentType(),
                synthesisResponse.getMessageType(), "SYNTHESIS", synthesisResponse.getSynthesisTitle(), synthesisResponse.getSynthesisArgument()));
        roundState.setMessageRecords(records);
        return roundState;
    }

    private DiscussionMessageRecord buildDiscussionRecord(Integer roundNo,
                                                          LearningAgentTypeEnum agentType,
                                                          AgentMessageTypeEnum messageType,
                                                          String speakerRole,
                                                          String summary,
                                                          String content) {
        DiscussionMessageRecord record = new DiscussionMessageRecord();
        record.setTurnNo(roundNo);
        record.setSpeakerAgentType(agentType);
        record.setMessageType(messageType);
        record.setSpeakerRole(speakerRole);
        record.setSummary(summary);
        record.setContent(content);
        record.setStudentInterventionPlaceholder("预留学生介入内容");
        record.setCreatedTime(LocalDateTime.now());
        return record;
    }

    private AgentMessageEnvelope buildMessage(Long sessionId,
                                              LearningAgentTypeEnum agentType,
                                              AgentMessageTypeEnum messageType,
                                              String stageCode,
                                              String title,
                                              String summary,
                                              Map<String, Object> structuredContent) {
        AgentMessagePayload payload = new AgentMessagePayload();
        payload.setTitle(title);
        payload.setSummary(summary);
        payload.setStructuredContent(new LinkedHashMap<>(structuredContent));
        payload.setStudentInterventionPlaceholder("预留学生介入消息槽位");

        AgentMessageEnvelope envelope = new AgentMessageEnvelope();
        envelope.setMessageId(UUID.randomUUID().toString().replace("-", ""));
        envelope.setSessionId(sessionId);
        envelope.setAgentType(agentType);
        envelope.setMessageType(messageType);
        envelope.setStageCode(stageCode);
        envelope.setPayload(payload);
        envelope.setCreatedTime(LocalDateTime.now());
        return envelope;
    }
}
