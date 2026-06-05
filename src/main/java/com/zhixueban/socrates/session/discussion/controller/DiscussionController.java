package com.zhixueban.socrates.session.discussion.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.discussion.model.vo.StructuredDiscussionResultResponse;
import com.zhixueban.socrates.session.discussion.service.DiscussionFlowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 深度讨论控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions/{studySessionId}/discussion")
public class DiscussionController {

    /**
     * 深度讨论流程服务。
     */
    private final DiscussionFlowService discussionFlowService;

    public DiscussionController(DiscussionFlowService discussionFlowService) {
        this.discussionFlowService = discussionFlowService;
    }

    /**
     * 查询讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    @GetMapping
    public ApiResponse<StructuredDiscussionResultResponse> getDiscussion(@PathVariable Long studySessionId) {
        return ApiResponse.success(discussionFlowService.getDiscussion(studySessionId));
    }

    /**
     * 重新生成讨论记录。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化讨论结果
     */
    @PostMapping("/regenerate")
    public ApiResponse<StructuredDiscussionResultResponse> regenerateDiscussion(@PathVariable Long studySessionId) {
        return ApiResponse.success(discussionFlowService.regenerateDiscussion(studySessionId));
    }
}
