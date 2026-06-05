package com.zhixueban.socrates.session.model.vo;

/**
 * 确定性事实响应。
 *
 * <p>用于明确展示诊断、判题和掌握度计算没有交给 AI 决策。</p>
 *
 * @author Codex
 * @since 0.0.1
 */
public class DeterministicFactsResponse {

    /**
     * 诊断 Provider。
     */
    private String diagnosisProvider;

    /**
     * 判题方式。
     */
    private String judgeMode;

    /**
     * 掌握度计算方式。
     */
    private String masteryMode;

    public String getDiagnosisProvider() {
        return diagnosisProvider;
    }

    public void setDiagnosisProvider(String diagnosisProvider) {
        this.diagnosisProvider = diagnosisProvider;
    }

    public String getJudgeMode() {
        return judgeMode;
    }

    public void setJudgeMode(String judgeMode) {
        this.judgeMode = judgeMode;
    }

    public String getMasteryMode() {
        return masteryMode;
    }

    public void setMasteryMode(String masteryMode) {
        this.masteryMode = masteryMode;
    }
}
