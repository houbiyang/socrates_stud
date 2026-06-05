package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 练习记录实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("exercise_record")
public class ExerciseRecordEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 练习题主键。
     */
    @Column("exercise_item_id")
    private Long exerciseItemId;

    /**
     * 资源包主键。
     */
    @Column("resource_bundle_id")
    private Long resourceBundleId;

    /**
     * 学生主键。
     */
    @Column("student_id")
    private Long studentId;

    /**
     * 记录状态。
     */
    @Column("record_status")
    private String recordStatus;

    /**
     * 作答结果。
     */
    @Column("answer_result")
    private String answerResult;

    /**
     * 学生作答。
     */
    @Column("student_answer")
    private String studentAnswer;

    /**
     * 作答耗时秒数。
     */
    @Column("answer_duration_seconds")
    private Integer answerDurationSeconds;

    /**
     * 关联知识点编码。
     */
    @Column("linked_knowledge_code")
    private String linkedKnowledgeCode;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getExerciseItemId() {
        return exerciseItemId;
    }

    public void setExerciseItemId(Long exerciseItemId) {
        this.exerciseItemId = exerciseItemId;
    }

    public Long getResourceBundleId() {
        return resourceBundleId;
    }

    public void setResourceBundleId(Long resourceBundleId) {
        this.resourceBundleId = resourceBundleId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getRecordStatus() {
        return recordStatus;
    }

    public void setRecordStatus(String recordStatus) {
        this.recordStatus = recordStatus;
    }

    public String getAnswerResult() {
        return answerResult;
    }

    public void setAnswerResult(String answerResult) {
        this.answerResult = answerResult;
    }

    public String getStudentAnswer() {
        return studentAnswer;
    }

    public void setStudentAnswer(String studentAnswer) {
        this.studentAnswer = studentAnswer;
    }

    public Integer getAnswerDurationSeconds() {
        return answerDurationSeconds;
    }

    public void setAnswerDurationSeconds(Integer answerDurationSeconds) {
        this.answerDurationSeconds = answerDurationSeconds;
    }

    public String getLinkedKnowledgeCode() {
        return linkedKnowledgeCode;
    }

    public void setLinkedKnowledgeCode(String linkedKnowledgeCode) {
        this.linkedKnowledgeCode = linkedKnowledgeCode;
    }
}
