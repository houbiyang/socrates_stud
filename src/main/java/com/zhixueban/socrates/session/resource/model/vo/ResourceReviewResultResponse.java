package com.zhixueban.socrates.session.resource.model.vo;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 资源审核结果响应。
 *
 * @author Codex
 * @since 0.0.1
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResourceReviewResultResponse {

    /**
     * 是否通过。
     */
    private Boolean passed;

    /**
     * 审核问题。
     */
    private List<String> issues = new ArrayList<>();

    /**
     * 返工次数。
     */
    private Integer retryCount;

    /**
     * 审核时间。
     */
    private LocalDateTime reviewedAt;

    public Boolean getPassed() {
        return passed;
    }

    public void setPassed(Boolean passed) {
        this.passed = passed;
    }

    public List<String> getIssues() {
        return issues;
    }

    public void setIssues(List<String> issues) {
        this.issues = issues;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(LocalDateTime reviewedAt) {
        this.reviewedAt = reviewedAt;
    }
}
