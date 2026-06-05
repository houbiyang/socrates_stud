package com.zhixueban.socrates.session.practice.model.dto;

/**
 * 练习题单题提交请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ExerciseAnswerItemRequest {

    /**
     * 练习题主键。
     */
    private Long exerciseItemId;

    /**
     * 提交答案。
     */
    private String submittedAnswer;

    public Long getExerciseItemId() {
        return exerciseItemId;
    }

    public void setExerciseItemId(Long exerciseItemId) {
        this.exerciseItemId = exerciseItemId;
    }

    public String getSubmittedAnswer() {
        return submittedAnswer;
    }

    public void setSubmittedAnswer(String submittedAnswer) {
        this.submittedAnswer = submittedAnswer;
    }
}
