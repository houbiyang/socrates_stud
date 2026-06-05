package com.zhixueban.socrates.session.discussion.service;

import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;

/**
 * 深度讨论流程服务。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface DiscussionFlowService {

    /**
     * 查询讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    StructuredDiscussionResultResponse getDiscussion(Long studySessionId);

    /**
     * 根据学习规划重新生成讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    StructuredDiscussionResultResponse regenerateDiscussion(Long studySessionId);
}
