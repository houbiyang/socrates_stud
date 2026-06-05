package com.zhixueban.socrates.session.agent.model.dto;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 统一消息载荷。
 *
 * @author Codex
 * @since 0.0.1
 */
public class AgentMessagePayload implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 标题。
     */
    private String title;

    /**
     * 摘要。
     */
    private String summary;

    /**
     * 结构化内容。
     */
    private Map<String, Object> structuredContent = new LinkedHashMap<>();

    /**
     * 参考信息。
     */
    private List<String> references = new ArrayList<>();

    /**
     * 学生介入占位。
     */
    private String studentInterventionPlaceholder;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public Map<String, Object> getStructuredContent() {
        return structuredContent;
    }

    public void setStructuredContent(Map<String, Object> structuredContent) {
        this.structuredContent = structuredContent;
    }

    public List<String> getReferences() {
        return references;
    }

    public void setReferences(List<String> references) {
        this.references = references;
    }

    public String getStudentInterventionPlaceholder() {
        return studentInterventionPlaceholder;
    }

    public void setStudentInterventionPlaceholder(String studentInterventionPlaceholder) {
        this.studentInterventionPlaceholder = studentInterventionPlaceholder;
    }
}
