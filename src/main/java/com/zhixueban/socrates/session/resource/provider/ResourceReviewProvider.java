package com.zhixueban.socrates.session.resource.provider;

import com.zhixueban.socrates.session.diagnosis.model.vo.StructuredDiagnosisResultResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.ResourceReviewResultResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

/**
 * 资源审核 Provider。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface ResourceReviewProvider {

    /**
     * 审核资源包。
     *
     * @param resourceBundle 资源包
     * @param diagnosisResult 诊断结果
     * @param discussionResult 讨论结果
     * @return 审核结果
     */
    ResourceReviewResultResponse review(StructuredResourceBundleResponse resourceBundle,
                                        StructuredDiagnosisResultResponse diagnosisResult,
                                        StructuredDiscussionResultResponse discussionResult);
}
