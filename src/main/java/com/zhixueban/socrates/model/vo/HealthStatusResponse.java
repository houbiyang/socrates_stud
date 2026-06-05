package com.zhixueban.socrates.model.vo;

/**
 * 健康检查响应对象。
 *
 * @author Codex
 * @since 0.0.1
 */
public class HealthStatusResponse {

    /**
     * 当前服务状态。
     */
    private final String status;

    /**
     * 当前服务名称。
     */
    private final String service;

    public HealthStatusResponse(String status, String service) {
        this.status = status;
        this.service = service;
    }

    /**
     * 获取服务状态。
     *
     * @return 服务状态
     */
    public String getStatus() {
        return status;
    }

    /**
     * 获取服务名称。
     *
     * @return 服务名称
     */
    public String getService() {
        return service;
    }
}
