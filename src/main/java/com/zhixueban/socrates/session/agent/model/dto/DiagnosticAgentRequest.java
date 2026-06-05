package com.zhixueban.socrates.session.agent.model.dto;

/**
 * 诊断师 Agent 请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosticAgentRequest extends AbstractAgentRequest {

    /**
     * 会话目标摘要。
     */
    private String targetSummary;

    public String getTargetSummary() {
        return targetSummary;
    }

    public void setTargetSummary(String targetSummary) {
        this.targetSummary = targetSummary;
    }
}
