package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 知识点关系实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("knowledge_relation")
public class KnowledgeRelationEntity extends BaseEntity {

    /**
     * 源知识点主键。
     */
    @Column("source_knowledge_point_id")
    private Long sourceKnowledgePointId;

    /**
     * 目标知识点主键。
     */
    @Column("target_knowledge_point_id")
    private Long targetKnowledgePointId;

    /**
     * 关系类型。
     */
    @Column("relation_type")
    private String relationType;

    /**
     * 关系说明。
     */
    @Column("relation_description")
    private String relationDescription;

    public Long getSourceKnowledgePointId() {
        return sourceKnowledgePointId;
    }

    public void setSourceKnowledgePointId(Long sourceKnowledgePointId) {
        this.sourceKnowledgePointId = sourceKnowledgePointId;
    }

    public Long getTargetKnowledgePointId() {
        return targetKnowledgePointId;
    }

    public void setTargetKnowledgePointId(Long targetKnowledgePointId) {
        this.targetKnowledgePointId = targetKnowledgePointId;
    }

    public String getRelationType() {
        return relationType;
    }

    public void setRelationType(String relationType) {
        this.relationType = relationType;
    }

    public String getRelationDescription() {
        return relationDescription;
    }

    public void setRelationDescription(String relationDescription) {
        this.relationDescription = relationDescription;
    }
}
