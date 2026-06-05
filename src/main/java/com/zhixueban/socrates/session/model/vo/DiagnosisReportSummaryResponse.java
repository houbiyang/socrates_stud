package com.zhixueban.socrates.session.model.vo;

/**
 * 诊断报告摘要响应。
 *
 * @author Codex
 * @since 0.0.1
 */
public class DiagnosisReportSummaryResponse {

    /**
     * 诊断报告主键。
     */
    private Long diagnosisReportId;

    /**
     * 诊断状态。
     */
    private String diagnosisStatus;

    /**
     * 误区摘要。
     */
    private String misunderstandingSummary;

    /**
     * 报告内容。
     */
    private String reportContent;

    public Long getDiagnosisReportId() {
        return diagnosisReportId;
    }

    public void setDiagnosisReportId(Long diagnosisReportId) {
        this.diagnosisReportId = diagnosisReportId;
    }

    public String getDiagnosisStatus() {
        return diagnosisStatus;
    }

    public void setDiagnosisStatus(String diagnosisStatus) {
        this.diagnosisStatus = diagnosisStatus;
    }

    public String getMisunderstandingSummary() {
        return misunderstandingSummary;
    }

    public void setMisunderstandingSummary(String misunderstandingSummary) {
        this.misunderstandingSummary = misunderstandingSummary;
    }

    public String getReportContent() {
        return reportContent;
    }

    public void setReportContent(String reportContent) {
        this.reportContent = reportContent;
    }
}
