package com.zhixueban.socrates.session.learningplan.service;

import com.zhixueban.socrates.session.learningplan.model.vo.StructuredLearningPlanResponse;

/**
 * 学习规划流程服务。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface LearningPlanFlowService {

    /**
     * 查询学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    StructuredLearningPlanResponse getPlan(Long studySessionId);

    /**
     * 根据诊断结果重新生成学习规划。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化学习规划
     */
    StructuredLearningPlanResponse regeneratePlan(Long studySessionId);
}
