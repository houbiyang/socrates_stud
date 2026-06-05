package com.zhixueban.socrates.session.diagnosis.provider.impl;

import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerItemRequest;
import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisEvidenceResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionOptionResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.DiagnosisQuestionSetResponse;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.diagnosis.provider.DiagnosisProvider;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 基于规则的诊断能力实现。
 *
 * <p>当前只覆盖牛顿第二定律的最小诊断题和可解释规则。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
@Component
public class RuleBasedDiagnosisProvider implements DiagnosisProvider {

    /**
     * 牛顿第二定律默认知识点主键。
     */
    private static final Long NEWTON_SECOND_LAW_KNOWLEDGE_POINT_ID = 1L;

    /**
     * 诊断题定义。
     */
    private static final Map<String, QuestionRule> QUESTION_RULE_MAP = buildQuestionRuleMap();

    /**
     * 获取诊断题。
     *
     * @param studySessionId 学习会话主键
     * @param targetKnowledgePointId 目标知识点主键
     * @return 诊断题集合
     */
    @Override
    public DiagnosisQuestionSetResponse getQuestions(Long studySessionId, Long targetKnowledgePointId) {
        DiagnosisQuestionSetResponse response = new DiagnosisQuestionSetResponse();
        response.setStudySessionId(studySessionId);
        response.setTargetKnowledgePointId(resolveTargetKnowledgePointId(targetKnowledgePointId));
        response.setTargetKnowledgePointName("牛顿第二定律");
        response.setQuestions(QUESTION_RULE_MAP.values().stream()
                .map(this::toQuestionResponse)
                .toList());
        return response;
    }

    /**
     * 评估诊断答案。
     *
     * @param studySessionId 学习会话主键
     * @param targetKnowledgePointId 目标知识点主键
     * @param request 提交请求
     * @return 结构化诊断结果
     */
    @Override
    public StructuredDiagnosisResultResponse evaluate(Long studySessionId,
                                                      Long targetKnowledgePointId,
                                                      DiagnosisAnswerSubmitRequest request) {
        Map<String, String> answerMap = buildAnswerMap(request);
        int correctCount = 0;
        List<DiagnosisEvidenceResponse> evidenceList = new ArrayList<>();
        Set<String> prerequisiteGaps = new LinkedHashSet<>();
        Set<String> misconceptionTags = new LinkedHashSet<>();

        for (QuestionRule questionRule : QUESTION_RULE_MAP.values()) {
            String selectedOptionCode = answerMap.get(questionRule.questionCode());
            boolean correct = questionRule.correctOptionCode().equalsIgnoreCase(nullToBlank(selectedOptionCode));
            if (correct) {
                correctCount++;
            } else {
                prerequisiteGaps.addAll(questionRule.prerequisiteGaps());
                misconceptionTags.add(questionRule.misconceptionTag());
            }
            evidenceList.add(buildEvidence(questionRule, selectedOptionCode, correct));
        }

        double mastery = divide(correctCount, QUESTION_RULE_MAP.size());
        double confidence = calculateConfidence(answerMap.size(), mastery);
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(studySessionId);
        response.setTargetKnowledgePointId(resolveTargetKnowledgePointId(targetKnowledgePointId));
        response.setMastery(mastery);
        response.setConfidence(confidence);
        response.setPrerequisiteGaps(new ArrayList<>(prerequisiteGaps));
        response.setMisconceptionTags(new ArrayList<>(misconceptionTags));
        response.setEvidence(evidenceList);
        response.setNeedDiscussion(mastery < 0.8D || !misconceptionTags.isEmpty());
        response.setSummary(buildSummary(mastery, misconceptionTags));
        return response;
    }

    private DiagnosisQuestionResponse toQuestionResponse(QuestionRule questionRule) {
        DiagnosisQuestionResponse response = new DiagnosisQuestionResponse();
        response.setQuestionCode(questionRule.questionCode());
        response.setQuestionText(questionRule.questionText());
        response.setKnowledgePointId(NEWTON_SECOND_LAW_KNOWLEDGE_POINT_ID);
        response.setFocusAbility(questionRule.focusAbility());
        response.setOptions(questionRule.options().entrySet().stream()
                .map(entry -> buildOption(entry.getKey(), entry.getValue()))
                .toList());
        return response;
    }

    private DiagnosisQuestionOptionResponse buildOption(String optionCode, String optionText) {
        DiagnosisQuestionOptionResponse response = new DiagnosisQuestionOptionResponse();
        response.setOptionCode(optionCode);
        response.setOptionText(optionText);
        return response;
    }

    private Map<String, String> buildAnswerMap(DiagnosisAnswerSubmitRequest request) {
        Map<String, String> answerMap = new LinkedHashMap<>();
        if (request == null || request.getAnswers() == null) {
            return answerMap;
        }
        for (DiagnosisAnswerItemRequest answer : request.getAnswers()) {
            if (answer.getQuestionCode() != null && answer.getSelectedOptionCode() != null) {
                answerMap.put(answer.getQuestionCode(), answer.getSelectedOptionCode());
            }
        }
        return answerMap;
    }

    private DiagnosisEvidenceResponse buildEvidence(QuestionRule questionRule,
                                                    String selectedOptionCode,
                                                    boolean correct) {
        DiagnosisEvidenceResponse response = new DiagnosisEvidenceResponse();
        response.setQuestionCode(questionRule.questionCode());
        response.setCorrect(correct);
        response.setSelectedOptionCode(selectedOptionCode);
        response.setCorrectOptionCode(questionRule.correctOptionCode());
        response.setEvidenceSummary(correct
                ? "该题作答正确，说明当前规则下暂未暴露该能力点问题"
                : questionRule.evidenceSummary());
        return response;
    }

    private double calculateConfidence(int answeredCount, double mastery) {
        double answerCompleteness = divide(answeredCount, QUESTION_RULE_MAP.size());
        double rawConfidence = 0.5D + answerCompleteness * 0.3D + Math.abs(mastery - 0.5D) * 0.2D;
        return round(Math.min(rawConfidence, 0.9D));
    }

    private String buildSummary(double mastery, Set<String> misconceptionTags) {
        if (misconceptionTags.isEmpty()) {
            return "牛顿第二定律诊断通过，当前未识别出明显误区";
        }
        if (mastery < 0.5D) {
            return "牛顿第二定律掌握度偏低，需先补齐受力分析与合力判断";
        }
        return "牛顿第二定律存在局部误区，建议围绕合力、质量与加速度关系继续讨论";
    }

    private Long resolveTargetKnowledgePointId(Long targetKnowledgePointId) {
        return targetKnowledgePointId == null ? NEWTON_SECOND_LAW_KNOWLEDGE_POINT_ID : targetKnowledgePointId;
    }

    private double divide(int numerator, int denominator) {
        if (denominator == 0) {
            return 0D;
        }
        return round((double) numerator / denominator);
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private String nullToBlank(String value) {
        return value == null ? "" : value;
    }

    private static Map<String, QuestionRule> buildQuestionRuleMap() {
        Map<String, QuestionRule> questionRuleMap = new LinkedHashMap<>();
        questionRuleMap.put("N2L-001", new QuestionRule(
                "N2L-001",
                "水平面上小车受到向右的 6N 拉力和向左的 2N 摩擦力，质量 2kg。小车加速度大小是多少？",
                "合力与加速度大小",
                Map.of(
                        "A", "1 m/s^2",
                        "B", "2 m/s^2",
                        "C", "3 m/s^2",
                        "D", "4 m/s^2"
                ),
                "B",
                "NET_FORCE_OMISSION",
                List.of("受力分析", "合力计算"),
                "该题错误通常说明没有先求合力，容易把单个外力直接代入 F=ma"
        ));
        questionRuleMap.put("N2L-002", new QuestionRule(
                "N2L-002",
                "同样大小的合力作用在 1kg 和 2kg 两个物体上，哪个物体加速度更大？",
                "质量与加速度关系",
                Map.of(
                        "A", "1kg 物体更大",
                        "B", "2kg 物体更大",
                        "C", "一样大",
                        "D", "无法判断"
                ),
                "A",
                "MASS_ACCELERATION_RELATION_ERROR",
                List.of("牛顿第二定律比例关系"),
                "该题错误通常说明没有理解合力一定时加速度与质量成反比"
        ));
        questionRuleMap.put("N2L-003", new QuestionRule(
                "N2L-003",
                "物体向右运动但受到的合力向左，此时加速度方向应如何判断？",
                "合力方向与加速度方向",
                Map.of(
                        "A", "一定向右，因为物体正在向右运动",
                        "B", "一定向左，因为加速度方向与合力方向一致",
                        "C", "一定为零",
                        "D", "与速度大小相同"
                ),
                "B",
                "FORCE_ACCELERATION_DIRECTION_CONFUSION",
                List.of("合力方向判断", "速度与加速度区分"),
                "该题错误通常说明把速度方向误当成加速度方向"
        ));
        return questionRuleMap;
    }

    private record QuestionRule(String questionCode,
                                String questionText,
                                String focusAbility,
                                Map<String, String> options,
                                String correctOptionCode,
                                String misconceptionTag,
                                List<String> prerequisiteGaps,
                                String evidenceSummary) {
    }
}
