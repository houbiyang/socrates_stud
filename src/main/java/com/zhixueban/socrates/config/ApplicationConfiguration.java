package com.zhixueban.socrates.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 应用基础配置。
 *
 * @author Codex
 * @since 0.0.1
 */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, SseProperties.class})
public class ApplicationConfiguration {
}
