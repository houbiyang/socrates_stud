package com.zhixueban.socrates.session.resource.service;

import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;

/**
 * 资源生成流程服务。
 *
 * @author Codex
 * @since 0.0.1
 */
public interface ResourceFlowService {

    /**
     * 查询资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    StructuredResourceBundleResponse getResourceBundle(Long studySessionId);

    /**
     * 根据诊断、规划和讨论重新生成资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    StructuredResourceBundleResponse regenerateResourceBundle(Long studySessionId);
}
