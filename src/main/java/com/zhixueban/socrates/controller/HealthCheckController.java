package com.zhixueban.socrates.controller;

import com.zhixueban.socrates.common.ApiResponse;
import com.zhixueban.socrates.model.vo.HealthStatusResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查控制器。
 *
 * @author Codex
 * @since 0.0.1
 */
@RestController
@RequestMapping("/health")
public class HealthCheckController {

    /**
     * 服务名称。
     */
    @Value("${spring.application.name}")
    private String applicationName;

    /**
     * 执行健康检查。
     *
     * @return 健康检查结果
     */
    @GetMapping
    public ApiResponse<HealthStatusResponse> health() {
        return ApiResponse.success(new HealthStatusResponse("UP", applicationName));
    }
}
