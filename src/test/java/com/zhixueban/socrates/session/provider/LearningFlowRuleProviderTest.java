package com.zhixueban.socrates.session.provider;

import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerItemRequest;
import com.zhixueban.socrates.session.diagnosis.model.dto.DiagnosisAnswerSubmitRequest;
import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.diagnosis.provider.impl.RuleBasedDiagnosisProvider;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.provider.impl.RuleBasedDiscussionProvider;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.provider.impl.RuleBasedLearningPlanProvider;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.provider.impl.RuleBasedResourceProvider;
import com.zhixueban.socrates.session.resource.provider.impl.RuleBasedResourceReviewProvider;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 学习主链路规则 Provider 回归测试。
 *
 * <p>只验证规则输出，不依赖 MySQL、Redis 或外部模型。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
class LearningFlowRuleProviderTest {

    private final RuleBasedDiagnosisProvider diagnosisProvider = new RuleBasedDiagnosisProvider();

    private final RuleBasedLearningPlanProvider learningPlanProvider = new RuleBasedLearningPlanProvider();

    private final RuleBasedDiscussionProvider discussionProvider = new RuleBasedDiscussionProvider();

    private final RuleBasedResourceProvider resourceProvider = new RuleBasedResourceProvider();

    private final RuleBasedResourceReviewProvider resourceReviewProvider = new RuleBasedResourceReviewProvider();

    /**
     * 诊断规则应根据不同答案产生不同掌握度和误区标签。
     */
    @Test
    void diagnosisShouldGenerateDifferentMasteryAndMisconceptionTagsByAnswers() {
        StructuredDiagnosisResultResponse allCorrect = diagnosisProvider.evaluate(1L, 1L, diagnosisAnswers("B", "A", "B"));
        StructuredDiagnosisResultResponse directionWrong = diagnosisProvider.evaluate(2L, 1L, diagnosisAnswers("B", "A", "A"));
        StructuredDiagnosisResultResponse forceWrong = diagnosisProvider.evaluate(3L, 1L, diagnosisAnswers("A", "A", "B"));

        assertEquals(1D, allCorrect.getMastery());
        assertFalse(allCorrect.getNeedDiscussion());
        assertTrue(allCorrect.getMisconceptionTags().isEmpty());

        assertEquals(0.67D, directionWrong.getMastery());
        assertTrue(directionWrong.getNeedDiscussion());
        assertTrue(directionWrong.getMisconceptionTags().contains("FORCE_ACCELERATION_DIRECTION_CONFUSION"));

        assertEquals(0.67D, forceWrong.getMastery());
        assertTrue(forceWrong.getMisconceptionTags().contains("NET_FORCE_OMISSION"));
        assertNotEquals(directionWrong.getMisconceptionTags(), forceWrong.getMisconceptionTags());
    }

    /**
     * 学习规划规则应覆盖补弱、误区讨论和进阶练习三类路径。
     */
    @Test
    void learningPlanShouldRouteByMasteryAndMisconceptionTags() {
        StructuredLearningPlanResponse lowMasteryPlan = learningPlanProvider.generate(diagnosis(0.2D, List.of("NET_FORCE_OMISSION")));
        StructuredLearningPlanResponse misconceptionPlan = learningPlanProvider.generate(diagnosis(0.67D, List.of("FORCE_ACCELERATION_DIRECTION_CONFUSION")));
        StructuredLearningPlanResponse advancedPlan = learningPlanProvider.generate(diagnosis(1D, List.of()));

        assertEquals("PREREQUISITE_REPAIR", lowMasteryPlan.getPathType());
        assertFalse(lowMasteryPlan.getNeedDiscussion());
        assertTrue(lowMasteryPlan.getPrerequisiteRepairItems().contains("受力分析完整性检查"));

        assertEquals("MISCONCEPTION_DISCUSSION", misconceptionPlan.getPathType());
        assertTrue(misconceptionPlan.getNeedDiscussion());
        assertTrue(misconceptionPlan.getDiscussionFocus().get(0).contains("加速度方向"));

        assertEquals("ADVANCED_PRACTICE", advancedPlan.getPathType());
        assertFalse(advancedPlan.getNeedDiscussion());
        assertTrue(advancedPlan.getDiscussionFocus().get(0).contains("进阶讨论"));
    }

    /**
     * 深度讨论应依赖 discussionFocus，并将反方质疑绑定到误区标签。
     */
    @Test
    void discussionShouldDependOnFocusAndBindMisconceptionTags() {
        StructuredDiagnosisResultResponse forceDiagnosis = diagnosis(0.67D, List.of("NET_FORCE_OMISSION"));
        StructuredLearningPlanResponse forcePlan = learningPlanProvider.generate(forceDiagnosis);
        StructuredDiscussionResultResponse forceDiscussion = discussionProvider.generate(forcePlan, forceDiagnosis);

        StructuredDiagnosisResultResponse massDiagnosis = diagnosis(0.67D, List.of("MASS_ACCELERATION_RELATION_ERROR"));
        StructuredLearningPlanResponse massPlan = learningPlanProvider.generate(massDiagnosis);
        StructuredDiscussionResultResponse massDiscussion = discussionProvider.generate(massPlan, massDiagnosis);

        assertEquals(6, forceDiscussion.getMessages().size());
        assertEquals(6, massDiscussion.getMessages().size());
        assertNotEquals(forceDiscussion.getMessages().get(0).getDiscussionFocus(), massDiscussion.getMessages().get(0).getDiscussionFocus());
        assertTrue(forceDiscussion.getMessages().stream().anyMatch(message -> "NET_FORCE_OMISSION".equals(message.getMisconceptionTarget())));
        assertTrue(massDiscussion.getMessages().stream().anyMatch(message -> "MASS_ACCELERATION_RELATION_ERROR".equals(message.getMisconceptionTarget())));
        assertTrue(forceDiscussion.getSynthesisConclusion().contains("后续资源"));
    }

    /**
     * 资源包应依赖诊断、规划、讨论结果，审核规则应能识别失败项。
     */
    @Test
    void resourceShouldDependOnUpstreamResultsAndReviewShouldFindIssues() {
        StructuredDiagnosisResultResponse forceDiagnosis = diagnosis(0.67D, List.of("NET_FORCE_OMISSION"));
        StructuredLearningPlanResponse forcePlan = learningPlanProvider.generate(forceDiagnosis);
        StructuredDiscussionResultResponse forceDiscussion = discussionProvider.generate(forcePlan, forceDiagnosis);
        StructuredResourceBundleResponse forceResource = resourceProvider.generate(forceDiagnosis, forcePlan, forceDiscussion, 0);

        StructuredDiagnosisResultResponse massDiagnosis = diagnosis(0.67D, List.of("MASS_ACCELERATION_RELATION_ERROR"));
        StructuredLearningPlanResponse massPlan = learningPlanProvider.generate(massDiagnosis);
        StructuredDiscussionResultResponse massDiscussion = discussionProvider.generate(massPlan, massDiagnosis);
        StructuredResourceBundleResponse massResource = resourceProvider.generate(massDiagnosis, massPlan, massDiscussion, 0);

        assertNotEquals(forceResource.getDiscussionSummary(), massResource.getDiscussionSummary());
        assertTrue(forceResource.getMisconceptionCorrection().contains("NET_FORCE_OMISSION"));
        assertTrue(forceResource.getDiscussionSummary().contains("NET_FORCE_OMISSION"));
        assertTrue(massResource.getDiscussionSummary().contains("MASS_ACCELERATION_RELATION_ERROR"));

        ResourceReviewResultResponse passed = resourceReviewProvider.review(forceResource, forceDiagnosis, forceDiscussion);
        assertTrue(passed.getPassed());

        forceResource.setExplanation("");
        forceResource.setRetryCount(2);
        ResourceReviewResultResponse failed = resourceReviewProvider.review(forceResource, forceDiagnosis, forceDiscussion);
        assertFalse(failed.getPassed());
        assertEquals(2, failed.getRetryCount());
        assertTrue(failed.getIssues().contains("explanation 不能为空"));
    }

    private DiagnosisAnswerSubmitRequest diagnosisAnswers(String firstAnswer,
                                                          String secondAnswer,
                                                          String thirdAnswer) {
        DiagnosisAnswerSubmitRequest request = new DiagnosisAnswerSubmitRequest();
        request.setAnswers(List.of(
                answer("N2L-001", firstAnswer),
                answer("N2L-002", secondAnswer),
                answer("N2L-003", thirdAnswer)
        ));
        return request;
    }

    private DiagnosisAnswerItemRequest answer(String questionCode,
                                              String selectedOptionCode) {
        DiagnosisAnswerItemRequest request = new DiagnosisAnswerItemRequest();
        request.setQuestionCode(questionCode);
        request.setSelectedOptionCode(selectedOptionCode);
        return request;
    }

    private StructuredDiagnosisResultResponse diagnosis(double mastery,
                                                        List<String> misconceptionTags) {
        StructuredDiagnosisResultResponse response = new StructuredDiagnosisResultResponse();
        response.setStudySessionId(100L);
        response.setTargetKnowledgePointId(1L);
        response.setMastery(mastery);
        response.setConfidence(0.8D);
        response.setPrerequisiteGaps(List.of("受力分析", "合力计算"));
        response.setMisconceptionTags(misconceptionTags);
        response.setNeedDiscussion(mastery >= 0.35D && mastery <= 0.8D && !misconceptionTags.isEmpty());
        response.setSummary("测试诊断结果");
        return response;
    }
}
