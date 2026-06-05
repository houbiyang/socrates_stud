package com.zhixueban.socrates.session.practice.model.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 练习答案提交请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class ExerciseAnswerSubmitRequest {

    /**
     * 作答耗时秒数。
     */
    private Integer answerDurationSeconds;

    /**
     * 答案列表。
     */
    private List<ExerciseAnswerItemRequest> answers = new ArrayList<>();

    public Integer getAnswerDurationSeconds() {
        return answerDurationSeconds;
    }

    public void setAnswerDurationSeconds(Integer answerDurationSeconds) {
        this.answerDurationSeconds = answerDurationSeconds;
    }

    public List<ExerciseAnswerItemRequest> getAnswers() {
        return answers;
    }

    public void setAnswers(List<ExerciseAnswerItemRequest> answers) {
        this.answers = answers;
    }
}
