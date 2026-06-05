package com.zhixueban.socrates.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * SSE 配置属性。
 *
 * @author Codex
 * @since 0.0.1
 */
@ConfigurationProperties(prefix = "app.sse")
public class SseProperties {

    /**
     * 默认连接超时时间，单位为毫秒。
     */
    private long defaultTimeoutMillis = 1_800_000L;

    /**
     * 获取默认连接超时时间。
     *
     * @return 默认连接超时时间
     */
    public long getDefaultTimeoutMillis() {
        return defaultTimeoutMillis;
    }

    /**
     * 设置默认连接超时时间。
     *
     * @param defaultTimeoutMillis 默认连接超时时间
     */
    public void setDefaultTimeoutMillis(long defaultTimeoutMillis) {
        this.defaultTimeoutMillis = defaultTimeoutMillis;
    }
}
