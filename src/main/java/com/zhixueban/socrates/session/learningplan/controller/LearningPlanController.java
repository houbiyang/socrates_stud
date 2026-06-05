package com.zhixueban.socrates.session.learningplan.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;
import com.zhixueban.socrates.session.learningplan.service.LearningPlanFlowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 学习规划控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions/{studySessionId}/learning-plan")
public class LearningPlanController {

    /**
     * 学习规划流程服务。
     */
    private final LearningPlanFlowService learningPlanFlowService;

    public LearningPlanController(LearningPlanFlowService learningPlanFlowService) {
        this.learningPlanFlowService = learningPlanFlowService;
    }

    /**
     * 查询学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    @GetMapping
    public ApiResponse<StructuredLearningPlanResponse> getPlan(@PathVariable Long studySessionId) {
        return ApiResponse.success(learningPlanFlowService.getPlan(studySessionId));
    }

    /**
     * 重新生成学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    @PostMapping("/regenerate")
    public ApiResponse<StructuredLearningPlanResponse> regeneratePlan(@PathVariable Long studySessionId) {
        return ApiResponse.success(learningPlanFlowService.regeneratePlan(studySessionId));
    }
}
