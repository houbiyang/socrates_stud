package com.zhixueban.socrates.session.resource.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.session.resource.model.vo.StructuredResourceBundleResponse;
import com.zhixueban.socrates.session.resource.service.ResourceFlowService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 资源包控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/sessions/{studySessionId}/resources")
public class ResourceController {

    /**
     * 资源生成流程服务。
     */
    private final ResourceFlowService resourceFlowService;

    public ResourceController(ResourceFlowService resourceFlowService) {
        this.resourceFlowService = resourceFlowService;
    }

    /**
     * 查询资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    @GetMapping
    public ApiResponse<StructuredResourceBundleResponse> getResourceBundle(@PathVariable Long studySessionId) {
        return ApiResponse.success(resourceFlowService.getResourceBundle(studySessionId));
    }

    /**
     * 重新生成资源包。
     *
     * @param studySessionId 学习会话主键
     * @return 结构化资源包
     */
    @PostMapping("/regenerate")
    public ApiResponse<StructuredResourceBundleResponse> regenerateResourceBundle(@PathVariable Long studySessionId) {
        return ApiResponse.success(resourceFlowService.regenerateResourceBundle(studySessionId));
    }
}
