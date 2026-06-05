package com.zhixueban.socrates.session.discussion.provider.impl;

import com.zhixueban.socrates.session.agent.enums.AgentMessageTypeEnum;
import com.zhixueban.socrates.session.agent.enums.LearningAgentTypeEnum;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionMessageResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.DiscussionProvider;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 基于规则的深度讨论 Provider。
 *
 * <p>当前围绕牛顿第二定律，按学习规划的讨论焦点生成最多两轮结构化讨论。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedDiscussionProvider implements DiscussionProvider {

    /**
     * 根据学习规划和诊断结果生成深度讨论。
     *
     * @param learningPlan 结构化学习规划
     * @param diagnosisResult 结构化诊断结果
     * @return 结构化讨论结果
     */
    @Override
    public StructuredDiscussionResultResponse generate(StructuredLearningPlanResponse learningPlan,
                                                       StructuredDiagnosisResultResponse diagnosisResult) {
        StructuredDiscussionResultResponse response = new StructuredDiscussionResultResponse();
        response.setSessionId(learningPlan.getSessionId());
        response.setTargetKnowledgePointId(learningPlan.getTargetKnowledgePointId());
        response.setDiscussionFocus(learningPlan.getDiscussionFocus());

        if (!Boolean.TRUE.equals(learningPlan.getNeedDiscussion())) {
            response.setSkipped(true);
            response.setSkipReason("learning_plan.needDiscussion=false，当前路径不进入深度讨论");
            response.setSynthesisConclusion("本轮按学习规划跳过深度讨论，直接进入后续资源或练习建议。");
            response.setNextAction("进入资源生成准备阶段");
            response.setMessages(List.of(buildMessage(
                    learningPlan,
                    resolvePrimaryFocus(learningPlan),
                    1,
                    LearningAgentTypeEnum.MODERATOR.name(),
                    AgentMessageTypeEnum.DISCUSSION_BRIEF.name(),
                    "跳过深度讨论",
                    response.getSkipReason(),
                    "学习规划路径为 " + learningPlan.getPathType(),
                    "",
                    response.getSynthesisConclusion(),
                    response.getNextAction()
            )));
            return response;
        }

        response.setSkipped(false);
        String primaryFocus = resolvePrimaryFocus(learningPlan);
        String misconceptionTarget = resolveMisconceptionTarget(diagnosisResult, primaryFocus);
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                1,
                LearningAgentTypeEnum.MODERATOR.name(),
                AgentMessageTypeEnum.DISCUSSION_BRIEF.name(),
                "第 1 轮讨论开场",
                "先围绕「" + primaryFocus + "」说明你会如何判断，再由正反方拆解。",
                "讨论焦点来自 learning_plan.discussionFocus",
                misconceptionTarget,
                "",
                "等待正方给出主解释路径"
        ));
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                1,
                LearningAgentTypeEnum.PRO.name(),
                AgentMessageTypeEnum.THESIS_ARGUMENT.name(),
                "正方主解释",
                buildProArgument(primaryFocus),
                "依据牛顿第二定律 F=ma，加速度由合力和质量共同决定。",
                misconceptionTarget,
                "",
                "交由反方检查误区和反例"
        ));
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                1,
                LearningAgentTypeEnum.CON.name(),
                AgentMessageTypeEnum.COUNTER_ARGUMENT.name(),
                "反方误区质疑",
                buildConArgument(primaryFocus, misconceptionTarget),
                "误区标签来自 diagnosis_report.misconceptionTags",
                misconceptionTarget,
                "",
                "进入第 2 轮修正解释"
        ));
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                2,
                LearningAgentTypeEnum.PRO.name(),
                AgentMessageTypeEnum.THESIS_ARGUMENT.name(),
                "正方修正解释",
                buildProRepairArgument(primaryFocus),
                "用受力分析、合力方向和 F=ma 三步闭环修正前一轮误区。",
                misconceptionTarget,
                "",
                "交由反方补充边界条件"
        ));
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                2,
                LearningAgentTypeEnum.CON.name(),
                AgentMessageTypeEnum.COUNTER_ARGUMENT.name(),
                "反方边界条件",
                buildBoundaryArgument(primaryFocus),
                "边界条件用于防止把结论机械套用到所有场景。",
                misconceptionTarget,
                "",
                "综合 Agent 输出结论"
        ));

        String synthesisConclusion = buildSynthesisConclusion(primaryFocus, misconceptionTarget);
        response.setSynthesisConclusion(synthesisConclusion);
        response.setNextAction("基于综合结论生成针对性资源包");
        response.getMessages().add(buildMessage(
                learningPlan,
                primaryFocus,
                2,
                LearningAgentTypeEnum.SYNTHESIS.name(),
                AgentMessageTypeEnum.SYNTHESIS_ARGUMENT.name(),
                "综合结论",
                synthesisConclusion,
                "综合正方解释、反方质疑和边界条件。",
                misconceptionTarget,
                synthesisConclusion,
                response.getNextAction()
        ));
        return response;
    }

    private StructuredDiscussionMessageResponse buildMessage(StructuredLearningPlanResponse learningPlan,
                                                             String discussionFocus,
                                                             Integer roundNo,
                                                             String speakerAgent,
                                                             String messageType,
                                                             String argumentTitle,
                                                             String argumentContent,
                                                             String evidence,
                                                             String misconceptionTarget,
                                                             String synthesisConclusion,
                                                             String nextAction) {
        StructuredDiscussionMessageResponse response = new StructuredDiscussionMessageResponse();
        response.setSessionId(learningPlan.getSessionId());
        response.setTargetKnowledgePointId(learningPlan.getTargetKnowledgePointId());
        response.setDiscussionFocus(discussionFocus);
        response.setRoundNo(roundNo);
        response.setSpeakerAgent(speakerAgent);
        response.setMessageType(messageType);
        response.setArgumentTitle(argumentTitle);
        response.setArgumentContent(argumentContent);
        response.setEvidence(evidence);
        response.setMisconceptionTarget(misconceptionTarget);
        response.setStudentIntervention("预留学生追问、补充解释或选择继续讨论的占位字段");
        response.setSynthesisConclusion(synthesisConclusion);
        response.setNextAction(nextAction);
        response.setCreatedAt(LocalDateTime.now());
        return response;
    }

    private String resolvePrimaryFocus(StructuredLearningPlanResponse learningPlan) {
        if (learningPlan.getDiscussionFocus() == null || learningPlan.getDiscussionFocus().isEmpty()) {
            return "牛顿第二定律的合力、质量与加速度关系";
        }
        return learningPlan.getDiscussionFocus().get(0);
    }

    private String resolveMisconceptionTarget(StructuredDiagnosisResultResponse diagnosisResult,
                                              String discussionFocus) {
        if (discussionFocus.contains("质量")) {
            return "MASS_ACCELERATION_RELATION_ERROR";
        }
        if (discussionFocus.contains("加速度方向") || discussionFocus.contains("速度方向")) {
            return "FORCE_ACCELERATION_DIRECTION_CONFUSION";
        }
        if (discussionFocus.contains("合力")) {
            return "NET_FORCE_OMISSION";
        }
        if (diagnosisResult.getMisconceptionTags() == null || diagnosisResult.getMisconceptionTags().isEmpty()) {
            return "";
        }
        return diagnosisResult.getMisconceptionTags().get(0);
    }

    private String buildProArgument(String focus) {
        return "围绕「" + focus + "」，先列出所有外力，求出合力，再用 F=ma 判断加速度大小和方向。";
    }

    private String buildConArgument(String focus, String misconceptionTarget) {
        return "如果直接跳过受力分析，只凭题目中的某个力、速度方向或直觉判断，就会触发误区 "
                + misconceptionTarget + "，导致「" + focus + "」判断错误。";
    }

    private String buildProRepairArgument(String focus) {
        return "修正路径是：画受力图，区分单个力和合力，再把合力方向映射为加速度方向，最后检查质量对加速度大小的影响。";
    }

    private String buildBoundaryArgument(String focus) {
        return "边界条件是：物体速度方向不一定等于加速度方向，多个力同时作用时不能只看最大或最显眼的力。";
    }

    private String buildSynthesisConclusion(String focus, String misconceptionTarget) {
        return "关于「" + focus + "」的结论：先做完整受力分析，再确定合力，最后用 F=ma 判断加速度。后续资源应重点围绕误区 "
                + misconceptionTarget + " 设计例题、图示和纠偏练习。";
    }
}
