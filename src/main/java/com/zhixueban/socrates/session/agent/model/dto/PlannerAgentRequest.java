package com.zhixueban.socrates.session.agent.model.dto;

/**
 * 规划师 Agent 请求。
 *
 * @author Codex
 * @since 0.0.1
 */
public class PlannerAgentRequest extends AbstractAgentRequest {

    /**
     * 输入诊断摘要。
     */
    private String diagnosisSummary;

    public String getDiagnosisSummary() {
        return diagnosisSummary;
    }

    public void setDiagnosisSummary(String diagnosisSummary) {
        this.diagnosisSummary = diagnosisSummary;
    }
}
