package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 练习题实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("exercise_item")
public class ExerciseItemEntity extends BaseEntity {

    /**
     * 资源包主键。
     */
    @Column("resource_bundle_id")
    private Long resourceBundleId;

    /**
     * 主知识点主键。
     */
    @Column("primary_knowledge_point_id")
    private Long primaryKnowledgePointId;

    /**
     * 题目类型。
     */
    @Column("item_type")
    private String itemType;

    /**
     * 难度等级。
     */
    @Column("difficulty_level")
    private String difficultyLevel;

    /**
     * 题干内容。
     */
    @Column("stem_text")
    private String stemText;

    /**
     * 参考答案。
     */
    @Column("reference_answer")
    private String referenceAnswer;

    /**
     * 解析内容。
     */
    @Column("analysis_content")
    private String analysisContent;

    /**
     * 题目状态。
     */
    @Column("item_status")
    private String itemStatus;

    public Long getResourceBundleId() {
        return resourceBundleId;
    }

    public void setResourceBundleId(Long resourceBundleId) {
        this.resourceBundleId = resourceBundleId;
    }

    public Long getPrimaryKnowledgePointId() {
        return primaryKnowledgePointId;
    }

    public void setPrimaryKnowledgePointId(Long primaryKnowledgePointId) {
        this.primaryKnowledgePointId = primaryKnowledgePointId;
    }

    public String getItemType() {
        return itemType;
    }

    public void setItemType(String itemType) {
        this.itemType = itemType;
    }

    public String getDifficultyLevel() {
        return difficultyLevel;
    }

    public void setDifficultyLevel(String difficultyLevel) {
        this.difficultyLevel = difficultyLevel;
    }

    public String getStemText() {
        return stemText;
    }

    public void setStemText(String stemText) {
        this.stemText = stemText;
    }

    public String getReferenceAnswer() {
        return referenceAnswer;
    }

    public void setReferenceAnswer(String referenceAnswer) {
        this.referenceAnswer = referenceAnswer;
    }

    public String getAnalysisContent() {
        return analysisContent;
    }

    public void setAnalysisContent(String analysisContent) {
        this.analysisContent = analysisContent;
    }

    public String getItemStatus() {
        return itemStatus;
    }

    public void setItemStatus(String itemStatus) {
        this.itemStatus = itemStatus;
    }
}
