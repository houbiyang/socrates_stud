package com.zhixueban.socrates.session.learningplan.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 结构化学习规划响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class StructuredLearningPlanResponse {

    /**
     * 学习会话主键。
     */
    private Long sessionId;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

    /**
     * 本次会话目标。
     */
    private String sessionGoal;

    /**
     * 路径类型。
     */
    private String pathType;

    /**
     * 前序补弱项。
     */
    private List<String> prerequisiteRepairItems = new ArrayList<>();

    /**
     * 讨论焦点。
     */
    private List<String> discussionFocus = new ArrayList<>();

    /**
     * 资源需求列表。
     */
    private List<String> resourceRequirements = new ArrayList<>();

    /**
     * 练习建议。
     */
    private LearningPlanExercisePlanResponse exercisePlan;

    /**
     * 是否需要进入深度讨论。
     */
    private Boolean needDiscussion;

    /**
     * 预计学习分钟数。
     */
    private Integer estimatedMinutes;

    /**
     * 规划依据。
     */
    private String planningReason;

    public Long getSessionId() {
        return sessionId;
    }

    public void setSessionId(Long sessionId) {
        this.sessionId = sessionId;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public String getSessionGoal() {
        return sessionGoal;
    }

    public void setSessionGoal(String sessionGoal) {
        this.sessionGoal = sessionGoal;
    }

    public String getPathType() {
        return pathType;
    }

    public void setPathType(String pathType) {
        this.pathType = pathType;
    }

    public List<String> getPrerequisiteRepairItems() {
        return prerequisiteRepairItems;
    }

    public void setPrerequisiteRepairItems(List<String> prerequisiteRepairItems) {
        this.prerequisiteRepairItems = prerequisiteRepairItems;
    }

    public List<String> getDiscussionFocus() {
        return discussionFocus;
    }

    public void setDiscussionFocus(List<String> discussionFocus) {
        this.discussionFocus = discussionFocus;
    }

    public List<String> getResourceRequirements() {
        return resourceRequirements;
    }

    public void setResourceRequirements(List<String> resourceRequirements) {
        this.resourceRequirements = resourceRequirements;
    }

    public LearningPlanExercisePlanResponse getExercisePlan() {
        return exercisePlan;
    }

    public void setExercisePlan(LearningPlanExercisePlanResponse exercisePlan) {
        this.exercisePlan = exercisePlan;
    }

    public Boolean getNeedDiscussion() {
        return needDiscussion;
    }

    public void setNeedDiscussion(Boolean needDiscussion) {
        this.needDiscussion = needDiscussion;
    }

    public Integer getEstimatedMinutes() {
        return estimatedMinutes;
    }

    public void setEstimatedMinutes(Integer estimatedMinutes) {
        this.estimatedMinutes = estimatedMinutes;
    }

    public String getPlanningReason() {
        return planningReason;
    }

    public void setPlanningReason(String planningReason) {
        this.planningReason = planningReason;
    }
}
