package com.zhixueban.socrates.session.learningplan.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 学习规划中的练习建议。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class LearningPlanExercisePlanResponse {

    /**
     * 建议练习数量。
     */
    private Integer itemCount;

    /**
     * 建议难度。
     */
    private String difficultyLevel;

    /**
     * 练习目的。
     */
    private String practiceGoal;

    public Integer getItemCount() {
        return itemCount;
    }

    public void setItemCount(Integer itemCount) {
        this.itemCount = itemCount;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public String getPracticeGoal() {
        return practiceGoal;
    }

    public void setPracticeGoal(String practiceGoal) {
        this.practiceGoal = practiceGoal;
    }
}
