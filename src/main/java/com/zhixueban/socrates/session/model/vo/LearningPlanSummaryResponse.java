package com.zhixueban.socrates.session.model.vo;

import com.zhixueban.socrates.session.learningplan.model.vo.LearningPlanExercisePlanResponse;

import java.util.ArrayList;
import java.util.List;

/**
 * 学习规划摘要响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class LearningPlanSummaryResponse {

    /**
     * 学习规划主键。
     */
    private Long learningPlanId;

    /**
     * 规划状态。
     */
    private String planStatus;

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

    public Long getLearningPlanId() {
        return learningPlanId;
    }

    public void setLearningPlanId(Long learningPlanId) {
        this.learningPlanId = learningPlanId;
    }

    public String getPlanStatus() {
        return planStatus;
    }

    public void setPlanStatus(String planStatus) {
        this.planStatus = planStatus;
    }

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
}
