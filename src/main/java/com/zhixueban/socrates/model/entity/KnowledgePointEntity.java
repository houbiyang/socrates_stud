package com.zhixueban.socrates.model.entity;

import com.mybatisflex.annotation.Column;
import com.mybatisflex.annotation.Table;

/**
 * 知识点实体。
 *
 * @author Codex
 * @since 0.0.1
 */
@Table("knowledge_point")
public class KnowledgePointEntity extends BaseEntity {

    /**
     * 知识点编码。
     */
    @Column("knowledge_code")
    private String knowledgeCode;

    /**
     * 学科名称。
     */
    @Column("subject_name")
    private String subjectName;

    /**
     * 模块名称。
     */
    @Column("module_name")
    private String moduleName;

    /**
     * 知识点名称。
     */
    @Column("knowledge_name")
    private String knowledgeName;

    /**
     * 知识点说明。
     */
    @Column("knowledge_description")
    private String knowledgeDescription;

    /**
     * 重要程度。
     */
    @Column("importance_level")
    private String importanceLevel;

    /**
     * 启用状态。
     */
    @Column("active_status")
    private String activeStatus;

    public String getKnowledgeCode() {
        return knowledgeCode;
    }

    public void setKnowledgeCode(String knowledgeCode) {
        this.knowledgeCode = knowledgeCode;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public String getModuleName() {
        return moduleName;
    }

    public void setModuleName(String moduleName) {
        this.moduleName = moduleName;
    }

    public String getKnowledgeName() {
        return knowledgeName;
    }

    public void setKnowledgeName(String knowledgeName) {
        this.knowledgeName = knowledgeName;
    }

    public String getKnowledgeDescription() {
        return knowledgeDescription;
    }

    public void setKnowledgeDescription(String knowledgeDescription) {
        this.knowledgeDescription = knowledgeDescription;
    }

    public String getImportanceLevel() {
        return importanceLevel;
    }

    public void setImportanceLevel(String importanceLevel) {
        this.importanceLevel = importanceLevel;
    }

    public String getActiveStatus() {
        return activeStatus;
    }

    public void setActiveStatus(String activeStatus) {
        this.activeStatus = activeStatus;
    }
}
