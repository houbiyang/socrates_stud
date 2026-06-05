package com.zhixueban.socrates.session.agent.model.vo;

import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 规划师 Agent 响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class PlannerAgentResponse extends AbstractAgentResponse {

    /**
     * 规划标题。
     */
    private String planTitle;

    /**
     * 规划目标。
     */
    private String planGoal;

    /**
     * 建议步骤。
     */
    private String recommendedSteps;

    /**
     * 重点知识点编码。
     */
    private String focusKnowledgeCodes;

    /**
     * 目标知识点主键。
     */
    private Long targetKnowledgePointId;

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

    public String getPlanTitle() {
        return planTitle;
    }

    public void setPlanTitle(String planTitle) {
        this.planTitle = planTitle;
    }

    public String getPlanGoal() {
        return planGoal;
    }

    public void setPlanGoal(String planGoal) {
        this.planGoal = planGoal;
    }

    public String getRecommendedSteps() {
        return recommendedSteps;
    }

    public void setRecommendedSteps(String recommendedSteps) {
        this.recommendedSteps = recommendedSteps;
    }

    public String getFocusKnowledgeCodes() {
        return focusKnowledgeCodes;
    }

    public void setFocusKnowledgeCodes(String focusKnowledgeCodes) {
        this.focusKnowledgeCodes = focusKnowledgeCodes;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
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
