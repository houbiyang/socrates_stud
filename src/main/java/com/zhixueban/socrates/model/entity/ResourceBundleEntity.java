package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 资源包实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("resource_bundle")
public class ResourceBundleEntity extends BaseEntity {

    /**
     * 学习会话主键。
     */
    @Column("study_session_id")
    private Long studySessionId;

    /**
     * 讨论轮次主键。
     */
    @Column("discussion_turn_id")
    private Long discussionTurnId;

    /**
     * 学习规划主键。
     */
    @Column("learning_plan_id")
    private Long learningPlanId;

    /**
     * 资源状态。
     */
    @Column("resource_status")
    private String resourceStatus;

    /**
     * 资源包标题。
     */
    @Column("bundle_title")
    private String bundleTitle;

    /**
     * 资源包类型。
     */
    @Column("bundle_type")
    private String bundleType;

    /**
     * 资源包摘要。
     */
    @Column("bundle_summary")
    private String bundleSummary;

    /**
     * 内容快照。
     */
    @Column("content_snapshot")
    private String contentSnapshot;

    public Long getStudySessionId() {
        return studySessionId;
    }

    public void setStudySessionId(Long studySessionId) {
        this.studySessionId = studySessionId;
    }

    public Long getDiscussionTurnId() {
        return discussionTurnId;
    }

    public void setDiscussionTurnId(Long discussionTurnId) {
        this.discussionTurnId = discussionTurnId;
    }

    public Long getLearningPlanId() {
        return learningPlanId;
    }

    public void setLearningPlanId(Long learningPlanId) {
        this.learningPlanId = learningPlanId;
    }

    public String getResourceStatus() {
        return resourceStatus;
    }

    public void setResourceStatus(String resourceStatus) {
        this.resourceStatus = resourceStatus;
    }

    public String getBundleTitle() {
        return bundleTitle;
    }

    public void setBundleTitle(String bundleTitle) {
        this.bundleTitle = bundleTitle;
    }

    public String getBundleType() {
        return bundleType;
    }

    public void setBundleType(String bundleType) {
        this.bundleType = bundleType;
    }

    public String getBundleSummary() {
        return bundleSummary;
    }

    public void setBundleSummary(String bundleSummary) {
        this.bundleSummary = bundleSummary;
    }

    public String getContentSnapshot() {
        return contentSnapshot;
    }

    public void setContentSnapshot(String contentSnapshot) {
        this.contentSnapshot = contentSnapshot;
    }
}
