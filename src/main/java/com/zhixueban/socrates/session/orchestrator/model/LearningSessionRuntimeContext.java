package com.zhixueban.socrates.session.orchestrator.model;

import com.zhixueban.socrates.common.StudySessionCacheState;
import com.zhixueban.socrates.model.entity.DiagnosisReportEntity;
import com.zhixueban.socrates.model.entity.DiscussionTurnEntity;
import com.zhixueban.socrates.model.entity.ExerciseItemEntity;
import com.zhixueban.socrates.model.entity.LearningPlanEntity;
import com.zhixueban.socrates.model.entity.ResourceBundleEntity;
import com.zhixueban.socrates.model.entity.StudentEntity;
import com.zhixueban.socrates.model.entity.StudySessionEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * 学习会话运行时上下文。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningSessionRuntimeContext {

    /**
     * 学习会话实体。
     */
    private StudySessionEntity studySession;

    /**
     * 学生实体。
     */
    private StudentEntity student;

    /**
     * 缓存状态。
     */
    private StudySessionCacheState cacheState;

    /**
     * 已有诊断报告。
     */
    private DiagnosisReportEntity diagnosisReport;

    /**
     * 已有学习规划。
     */
    private LearningPlanEntity learningPlan;

    /**
     * 已有讨论轮次。
     */
    private List<DiscussionTurnEntity> discussionTurns = new ArrayList<>();

    /**
     * 已有资源包。
     */
    private ResourceBundleEntity resourceBundle;

    /**
     * 已有练习题。
     */
    private List<ExerciseItemEntity> exerciseItems = new ArrayList<>();

    public StudySessionEntity getStudySession() {
        return studySession;
    }

    public void setStudySession(StudySessionEntity studySession) {
        this.studySession = studySession;
    }

    public StudentEntity getStudent() {
        return student;
    }

    public void setStudent(StudentEntity student) {
        this.student = student;
    }

    public StudySessionCacheState getCacheState() {
        return cacheState;
    }

    public void setCacheState(StudySessionCacheState cacheState) {
        this.cacheState = cacheState;
    }

    public DiagnosisReportEntity getDiagnosisReport() {
        return diagnosisReport;
    }

    public void setDiagnosisReport(DiagnosisReportEntity diagnosisReport) {
        this.diagnosisReport = diagnosisReport;
    }

    public LearningPlanEntity getLearningPlan() {
        return learningPlan;
    }

    public void setLearningPlan(LearningPlanEntity learningPlan) {
        this.learningPlan = learningPlan;
    }

    public List<DiscussionTurnEntity> getDiscussionTurns() {
        return discussionTurns;
    }

    public void setDiscussionTurns(List<DiscussionTurnEntity> discussionTurns) {
        this.discussionTurns = discussionTurns;
    }

    public ResourceBundleEntity getResourceBundle() {
        return resourceBundle;
    }

    public void setResourceBundle(ResourceBundleEntity resourceBundle) {
        this.resourceBundle = resourceBundle;
    }

    public List<ExerciseItemEntity> getExerciseItems() {
        return exerciseItems;
    }

    public void setExerciseItems(List<ExerciseItemEntity> exerciseItems) {
        this.exerciseItems = exerciseItems;
    }
}
