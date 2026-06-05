package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 讨论轮次实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("discussion_turn")
public class DiscussionTurnEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 学习规划主键。
     */
    @Column("learning_plan_id")
    private Long learningPlanId;

    /**
     * 轮次编号。
     */
    @Column("turn_no")
    private Integer turnNo;

    /**
     * 发言角色。
     */
    @Column("speaker_role")
    private String speakerRole;

    /**
     * 阶段编码。
     */
    @Column("stage_code")
    private String stageCode;

    /**
     * 问题内容。
     */
    @Column("question_text")
    private String questionText;

    /**
     * 回答内容。
     */
    @Column("answer_text")
    private String answerText;

    /**
     * 轮次总结。
     */
    @Column("turn_summary")
    private String turnSummary;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getLearningPlanId() {
        return learningPlanId;
    }

    public void setLearningPlanId(Long learningPlanId) {
        this.learningPlanId = learningPlanId;
    }

    public Integer getTurnNo() {
        return turnNo;
    }

    public void setTurnNo(Integer turnNo) {
        this.turnNo = turnNo;
    }

    public String getSpeakerRole() {
        return speakerRole;
    }

    public void setSpeakerRole(String speakerRole) {
        this.speakerRole = speakerRole;
    }

    public String getStageCode() {
        return stageCode;
    }

    public void setStageCode(String stageCode) {
        this.stageCode = stageCode;
    }

    public String getQuestionText() {
        return questionText;
    }

    public void setQuestionText(String questionText) {
        this.questionText = questionText;
    }

    public String getAnswerText() {
        return answerText;
    }

    public void setAnswerText(String answerText) {
        this.answerText = answerText;
    }

    public String getTurnSummary() {
        return turnSummary;
    }

    public void setTurnSummary(String turnSummary) {
        this.turnSummary = turnSummary;
    }
}
