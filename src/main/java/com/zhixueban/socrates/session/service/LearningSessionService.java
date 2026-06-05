package com.zhixueban.socrates.session.service;

import com.zhixueban.socrates.session.model.dto.LearningSessionCreateRequest;
import com.zhixueban.socrates.session.model.vo.LearningSessionDetailResponse;
import com.zhixueban.socrates.session.model.vo.LearningSessionOperateResponse;

/**
 * 学习会话服务接口。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface LearningSessionService {

    /**
     * 创建学习会话。
     *
     * @param request 创建请求
     * @return 操作响应
     */
    LearningSessionOperateResponse createSession(LearningSessionCreateRequest request);

    /**
     * 查询学习会话详情。
     *
     * @param studySessionId 学习会话主键
     * @return 会话详情
     */
    LearningSessionDetailResponse getSessionDetail(Long studySessionId);

    /**
     * 推进学习会话到下一阶段。
     *
     * @param studySessionId 学习会话主键
     * @return 操作响应
     */
    LearningSessionOperateResponse advanceSession(Long studySessionId);
}
